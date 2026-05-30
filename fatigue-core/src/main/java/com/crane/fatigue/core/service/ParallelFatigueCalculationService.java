package com.crane.fatigue.core.service;

import com.crane.fatigue.common.constant.FatigueConstants;
import com.crane.fatigue.common.model.*;
import com.crane.fatigue.common.util.CsvParserUtil;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class ParallelFatigueCalculationService {

    private final ExecutorService executorService;
    private final int chunkSize;
    private final MaterialProperty materialProperty;

    public ParallelFatigueCalculationService() {
        this(Runtime.getRuntime().availableProcessors(),
                FatigueConstants.DEFAULT_CHUNK_SIZE,
                MaterialProperty.getDefaultSteel());
    }

    public ParallelFatigueCalculationService(int threadCount, int chunkSize, MaterialProperty material) {
        this.executorService = Executors.newFixedThreadPool(threadCount);
        this.chunkSize = chunkSize;
        this.materialProperty = material;
    }

    public FatigueResult calculateFatigueLifeParallel(StressTimeSeries timeSeries) throws InterruptedException, ExecutionException {
        return calculateFatigueLifeParallel(timeSeries, FatigueConstants.DEFAULT_HOURS_PER_YEAR);
    }

    public FatigueResult calculateFatigueLifeParallel(StressTimeSeries timeSeries, int annualWorkingHours)
            throws InterruptedException, ExecutionException {

        double[] stressArray = extractStressArray(timeSeries);
        double durationHours = estimateDurationHoursFromSeries(timeSeries);

        return calculateFatigueLifeFromStressArray(
                stressArray, timeSeries.getCraneId(), timeSeries.getSensorId(),
                annualWorkingHours, durationHours);
    }

    public FatigueResult calculateFatigueLifeFromFile(File csvFile, String craneId, String sensorId,
                                                       int annualWorkingHours) throws IOException {
        return calculateFatigueLifeFromFile(csvFile, craneId, sensorId, annualWorkingHours, null);
    }

    public FatigueResult calculateFatigueLifeFromFile(File csvFile, String craneId, String sensorId,
                                                       int annualWorkingHours,
                                                       TemperatureBrittlenessTable temperatureTable) throws IOException {
        long startTime = System.currentTimeMillis();

        FatigueResult result = new FatigueResult();
        result.setTaskId(UUID.randomUUID().toString());
        result.setCraneId(craneId);
        result.setSensorId(sensorId);
        result.setStatus(FatigueConstants.TASK_STATUS_RUNNING);

        try {
            CsvParserUtil.CsvMetadata metadata = CsvParserUtil.scanCsvMetadata(csvFile);

            double sampleDurationHours = estimateDurationHoursFromMetadata(metadata);

            if (metadata.getTotalDataLines() <= chunkSize) {
                FatigueResult singleResult;
                if (temperatureTable != null && temperatureTable.isEnabled()) {
                    singleResult = calculateSingleChunkWithTemperature(
                            csvFile, craneId, sensorId, temperatureTable, annualWorkingHours);
                } else {
                    StressTimeSeries timeSeries = CsvParserUtil.parseCsvFile(csvFile, craneId, sensorId);
                    FatigueCalculationService singleService = new FatigueCalculationService(materialProperty);
                    singleResult = singleService.calculateFatigueLife(timeSeries, annualWorkingHours);
                }
                copyResultData(singleResult, result);
                result.setCalculationDurationMs(System.currentTimeMillis() - startTime);
                return result;
            }

            List<ChunkDamageResult> chunkResults;
            if (temperatureTable != null && temperatureTable.isEnabled()) {
                chunkResults = processFileInChunksWithTemperature(csvFile, craneId, sensorId, temperatureTable);
            } else {
                chunkResults = processFileInChunks(csvFile, craneId, sensorId);
            }

            aggregateChunkResults(result, chunkResults, annualWorkingHours, sampleDurationHours,
                    metadata.getTotalDataLines());

            result.setStatus(FatigueConstants.TASK_STATUS_COMPLETED);

        } catch (Exception e) {
            result.setStatus(FatigueConstants.TASK_STATUS_FAILED);
            result.setErrorMessage(e.getMessage());
        }

        result.setCalculationDurationMs(System.currentTimeMillis() - startTime);

        return result;
    }

    private FatigueResult calculateSingleChunkWithTemperature(File csvFile, String craneId, String sensorId,
                                                               TemperatureBrittlenessTable tempTable,
                                                               int annualWorkingHours) throws IOException {
        long startTime = System.currentTimeMillis();

        List<RainflowCycle> allCycles = new ArrayList<>();
        try (CsvParserUtil.TimedStressChunkIterator iterator = CsvParserUtil.createTimedChunkIterator(csvFile, chunkSize)) {
            while (iterator.hasNext()) {
                CsvParserUtil.TimedStressChunk chunk = iterator.next();
                double[] correctedStresses = FatigueCalculationService.applyTemperatureCorrection(
                        chunk.getTimestamps(), chunk.getStresses(), chunk.getLength(), tempTable);

                FatigueCalculationService service = new FatigueCalculationService(materialProperty);
                FatigueCalculationService.ChunkDamageResult cdr = service.calculateChunkDamage(correctedStresses);
                allCycles.addAll(cdr.getCycles());
            }
        }

        FatigueResult result = new FatigueResult();
        result.setCraneId(craneId);
        result.setSensorId(sensorId);
        result.setCycles(allCycles);
        result.setTotalCycles(allCycles.size());

        FatigueCalculationService finalService = new FatigueCalculationService(materialProperty);
        double finalDamage = finalService.calculateDamageDegree(allCycles);
        result.setDamageDegree(finalDamage);

        double annualDamageRate = finalDamage * 2000.0;
        double remainingLife = (finalDamage >= 1.0) ? 0.0 :
                (annualDamageRate > 0 ? (1.0 - finalDamage) / annualDamageRate : 100.0);
        result.setRemainingLifeYears(Math.min(remainingLife, 100.0));
        result.setStatus(FatigueConstants.TASK_STATUS_COMPLETED);
        result.setCalculationDurationMs(System.currentTimeMillis() - startTime);

        return result;
    }

    private List<ChunkDamageResult> processFileInChunks(File csvFile, String craneId, String sensorId)
            throws IOException {

        List<ChunkDamageResult> chunkResults = new ArrayList<>();
        AtomicInteger submittedCount = new AtomicInteger(0);

        try (CsvParserUtil.StressChunkIterator iterator = CsvParserUtil.createChunkIterator(csvFile, chunkSize)) {

            BlockingQueue<Future<ChunkDamageResult>> futureQueue = new LinkedBlockingQueue<>();
            int maxInFlight = Runtime.getRuntime().availableProcessors() * 2;

            while (iterator.hasNext()) {
                double[] chunk = iterator.next();
                int chunkIndex = iterator.getChunkIndex();

                while (submittedCount.get() - chunkResults.size() >= maxInFlight) {
                    Future<ChunkDamageResult> f = futureQueue.poll(100, TimeUnit.MILLISECONDS);
                    if (f != null) {
                        chunkResults.add(f.get());
                    }
                }

                Callable<ChunkDamageResult> task = () -> {
                    FatigueCalculationService service = new FatigueCalculationService(materialProperty);
                    FatigueCalculationService.ChunkDamageResult cdr = service.calculateChunkDamage(chunk);
                    return new ChunkDamageResult(chunkIndex, cdr.getCycles(), cdr.getDamageDegree(),
                            cdr.getCalculationDurationMs());
                };

                submittedCount.incrementAndGet();
                futureQueue.offer(executorService.submit(task));
            }

            Future<ChunkDamageResult> f;
            while ((f = futureQueue.poll()) != null) {
                chunkResults.add(f.get());
            }
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Parallel calculation interrupted", e);
        }

        chunkResults.sort(Comparator.comparingInt(cr -> cr.index));

        return chunkResults;
    }

    private List<ChunkDamageResult> processFileInChunksWithTemperature(
            File csvFile, String craneId, String sensorId, TemperatureBrittlenessTable tempTable)
            throws IOException {

        List<ChunkDamageResult> chunkResults = new ArrayList<>();
        AtomicInteger submittedCount = new AtomicInteger(0);

        try (CsvParserUtil.TimedStressChunkIterator iterator = CsvParserUtil.createTimedChunkIterator(csvFile, chunkSize)) {

            BlockingQueue<Future<ChunkDamageResult>> futureQueue = new LinkedBlockingQueue<>();
            int maxInFlight = Runtime.getRuntime().availableProcessors() * 2;

            while (iterator.hasNext()) {
                CsvParserUtil.TimedStressChunk chunk = iterator.next();
                int chunkIndex = iterator.getChunkIndex();

                while (submittedCount.get() - chunkResults.size() >= maxInFlight) {
                    Future<ChunkDamageResult> f = futureQueue.poll(100, TimeUnit.MILLISECONDS);
                    if (f != null) {
                        chunkResults.add(f.get());
                    }
                }

                final long[] timestamps = chunk.getTimestamps();
                final double[] stresses = chunk.getStresses();
                final int length = chunk.getLength();

                Callable<ChunkDamageResult> task = () -> {
                    FatigueCalculationService service = new FatigueCalculationService(materialProperty);
                    FatigueCalculationService.ChunkDamageResult cdr =
                            service.calculateChunkDamageWithTemperatureCorrection(
                                    timestamps, stresses, length, tempTable);
                    return new ChunkDamageResult(chunkIndex, cdr.getCycles(), cdr.getDamageDegree(),
                            cdr.getCalculationDurationMs());
                };

                submittedCount.incrementAndGet();
                futureQueue.offer(executorService.submit(task));
            }

            Future<ChunkDamageResult> f;
            while ((f = futureQueue.poll()) != null) {
                chunkResults.add(f.get());
            }
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Parallel calculation interrupted", e);
        }

        chunkResults.sort(Comparator.comparingInt(cr -> cr.index));

        return chunkResults;
    }

    private void aggregateChunkResults(FatigueResult aggregatedResult,
                                        List<ChunkDamageResult> chunkResults,
                                        int annualWorkingHours,
                                        double sampleDurationHours,
                                        int totalDataPoints) {

        List<RainflowCycle> allCycles = new ArrayList<>();
        double totalDamage = 0.0;
        long totalCalcTime = 0;

        for (ChunkDamageResult cr : chunkResults) {
            allCycles.addAll(cr.cycles);
            totalDamage += cr.damageDegree;
            totalCalcTime += cr.calculationDurationMs;
        }

        aggregatedResult.setCycles(allCycles);
        aggregatedResult.setTotalCycles(allCycles.size());

        FatigueCalculationService finalService = new FatigueCalculationService(materialProperty);
        double finalDamage = finalService.calculateDamageDegree(allCycles);
        aggregatedResult.setDamageDegree(finalDamage);

        double annualDamageRate = finalDamage * (FatigueConstants.DEFAULT_HOURS_PER_YEAR / sampleDurationHours);

        if (annualWorkingHours != FatigueConstants.DEFAULT_HOURS_PER_YEAR) {
            annualDamageRate = annualDamageRate * annualWorkingHours / FatigueConstants.DEFAULT_HOURS_PER_YEAR;
        }

        double remainingLife = (finalDamage >= 1.0) ? 0.0 :
                (annualDamageRate > 0 ? (1.0 - finalDamage) / annualDamageRate : 100.0);
        aggregatedResult.setRemainingLifeYears(Math.min(remainingLife, 100.0));
    }

    private FatigueResult calculateFatigueLifeFromStressArray(double[] stressArray, String craneId,
                                                               String sensorId, int annualWorkingHours,
                                                               double durationHours) {
        long startTime = System.currentTimeMillis();

        FatigueResult result = new FatigueResult();
        result.setCraneId(craneId);
        result.setSensorId(sensorId);

        FatigueCalculationService service = new FatigueCalculationService(materialProperty);
        FatigueCalculationService.ChunkDamageResult cdr = service.calculateChunkDamage(stressArray);

        double damageDegree = cdr.getDamageDegree();
        double annualDamageRate = damageDegree * (FatigueConstants.DEFAULT_HOURS_PER_YEAR / durationHours);

        if (annualWorkingHours != FatigueConstants.DEFAULT_HOURS_PER_YEAR) {
            annualDamageRate = annualDamageRate * annualWorkingHours / FatigueConstants.DEFAULT_HOURS_PER_YEAR;
        }

        double remainingLife = (damageDegree >= 1.0) ? 0.0 :
                (annualDamageRate > 0 ? (1.0 - damageDegree) / annualDamageRate : 100.0);

        result.setCycles(cdr.getCycles());
        result.setTotalCycles(cdr.getCycles().size());
        result.setDamageDegree(damageDegree);
        result.setRemainingLifeYears(Math.min(remainingLife, 100.0));
        result.setStatus(FatigueConstants.TASK_STATUS_COMPLETED);
        result.setCalculationDurationMs(System.currentTimeMillis() - startTime);

        return result;
    }

    private double[] extractStressArray(StressTimeSeries timeSeries) {
        List<StressTimeSeries.StressPoint> points = timeSeries.getDataPoints();
        double[] stresses = new double[points.size()];
        for (int i = 0; i < points.size(); i++) {
            stresses[i] = points.get(i).getStress();
        }
        return stresses;
    }

    private double estimateDurationHoursFromSeries(StressTimeSeries timeSeries) {
        List<StressTimeSeries.StressPoint> points = timeSeries.getDataPoints();
        if (points.size() < 2) {
            return 1.0;
        }
        long startTs = points.get(0).getTimestamp();
        long endTs = points.get(points.size() - 1).getTimestamp();
        long durationMs = endTs - startTs;
        if (durationMs <= 0) {
            return 1.0;
        }
        return durationMs / (1000.0 * 60.0 * 60.0);
    }

    private double estimateDurationHoursFromMetadata(CsvParserUtil.CsvMetadata metadata) {
        if (metadata.getFirstTimestamp() == Long.MIN_VALUE || metadata.getLastTimestamp() == Long.MIN_VALUE) {
            return 1.0;
        }
        long durationMs = metadata.getLastTimestamp() - metadata.getFirstTimestamp();
        if (durationMs <= 0) {
            return 1.0;
        }
        return durationMs / (1000.0 * 60.0 * 60.0);
    }

    private void copyResultData(FatigueResult source, FatigueResult target) {
        target.setCycles(source.getCycles());
        target.setTotalCycles(source.getTotalCycles());
        target.setDamageDegree(source.getDamageDegree());
        target.setRemainingLifeYears(source.getRemainingLifeYears());
        target.setStatus(source.getStatus());
        target.setErrorMessage(source.getErrorMessage());
    }

    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private static class ChunkDamageResult {
        final int index;
        final List<RainflowCycle> cycles;
        final double damageDegree;
        final long calculationDurationMs;

        ChunkDamageResult(int index, List<RainflowCycle> cycles, double damageDegree,
                          long calculationDurationMs) {
            this.index = index;
            this.cycles = cycles;
            this.damageDegree = damageDegree;
            this.calculationDurationMs = calculationDurationMs;
        }
    }
}
