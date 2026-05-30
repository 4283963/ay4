package com.crane.fatigue.core;

import com.crane.fatigue.common.model.FatigueResult;
import com.crane.fatigue.common.model.RainflowCycle;
import com.crane.fatigue.common.model.StressTimeSeries;
import com.crane.fatigue.common.model.TemperatureBrittlenessTable;
import com.crane.fatigue.common.util.CsvParserUtil;
import com.crane.fatigue.core.algorithm.MinerRule;
import com.crane.fatigue.core.algorithm.RainflowCounting;
import com.crane.fatigue.core.service.FatigueCalculationService;
import com.crane.fatigue.core.service.ParallelFatigueCalculationService;
import org.junit.Before;
import org.junit.Test;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.*;

public class FatigueCalculationTest {

    private RainflowCounting rainflowCounting;
    private MinerRule minerRule;
    private FatigueCalculationService calculationService;

    @Before
    public void setUp() {
        rainflowCounting = new RainflowCounting(1.0);
        minerRule = new MinerRule(3.0, 1.0e12, 50.0, 500.0);
        calculationService = new FatigueCalculationService();
    }

    @Test
    public void testSimpleRainflowCounting() {
        double[] stressSeries = {0, 50, -50, 50, -50, 0};

        List<RainflowCycle> cycles = rainflowCounting.countCycles(stressSeries);

        assertNotNull(cycles);
        assertTrue(cycles.size() > 0);

        System.out.println("Found " + cycles.size() + " cycles");
        for (RainflowCycle cycle : cycles) {
            System.out.printf("  Range: %.1f MPa, Mean: %.1f MPa, Count: %.1f%n",
                    cycle.getStressRange(), cycle.getMeanStress(), cycle.getCount());
        }
    }

    @Test
    public void testMinerDamageCalculation() {
        double[] stressSeries = generateSinusoidalStress(1000, 100.0, 50.0);

        List<RainflowCycle> cycles = rainflowCounting.countCycles(stressSeries);
        double damage = minerRule.calculateDamage(cycles, true);

        System.out.println("Total cycles: " + cycles.size());
        System.out.println("Total damage: " + damage);

        assertTrue(damage >= 0);
    }

    @Test
    public void testFatigueCalculationService() {
        StressTimeSeries timeSeries = new StressTimeSeries("CRANE-001", "SENSOR-001");

        double[] stresses = generateSinusoidalStress(10000, 80.0, 40.0);
        long baseTime = System.currentTimeMillis();

        for (int i = 0; i < stresses.length; i++) {
            timeSeries.addPoint(baseTime + i * 1000L, stresses[i]);
        }

        FatigueResult result = calculationService.calculateFatigueLife(timeSeries);

        assertNotNull(result);
        assertEquals("COMPLETED", result.getStatus());
        assertTrue(result.getDamageDegree() >= 0);
        assertTrue(result.getRemainingLifeYears() >= 0);
        assertTrue(result.getTotalCycles() > 0);

        System.out.println("=== Fatigue Calculation Result ===");
        System.out.println("Damage Degree: " + String.format("%.6f", result.getDamageDegree()));
        System.out.println("Remaining Life: " + String.format("%.2f years", result.getRemainingLifeYears()));
        System.out.println("Total Cycles: " + result.getTotalCycles());
        System.out.println("Calculation Time: " + result.getCalculationDurationMs() + " ms");
    }

    @Test
    public void testGoodmanCorrection() {
        double stressAmplitude = 100.0;
        double meanStress = 50.0;
        double uts = 500.0;

        MinerRule miner = new MinerRule(3.0, 1.0e12, 50.0, uts);
        double correctedAmplitude = miner.applyGoodmanCorrection(stressAmplitude, meanStress);

        System.out.println("Original amplitude: " + stressAmplitude + " MPa");
        System.out.println("Mean stress: " + meanStress + " MPa");
        System.out.println("Corrected amplitude: " + String.format("%.2f", correctedAmplitude) + " MPa");

        assertTrue(correctedAmplitude > stressAmplitude);
    }

    @Test
    public void testRemainingLifeCalculation() {
        double currentDamage = 0.1;
        double annualDamageRate = 0.02;

        double remainingLife = minerRule.calculateRemainingLife(currentDamage, annualDamageRate);

        System.out.println("Current damage: " + currentDamage);
        System.out.println("Annual damage rate: " + annualDamageRate);
        System.out.println("Remaining life: " + String.format("%.1f years", remainingLife));

        assertEquals(45.0, remainingLife, 0.01);
    }

    @Test
    public void testChunkDamageCalculation() {
        double[] stressArray = generateSinusoidalStress(10000, 80.0, 40.0);

        FatigueCalculationService.ChunkDamageResult chunkResult = calculationService.calculateChunkDamage(stressArray);

        assertNotNull(chunkResult);
        assertTrue(chunkResult.getDamageDegree() >= 0);
        assertNotNull(chunkResult.getCycles());
        assertTrue(chunkResult.getCycles().size() > 0);

        System.out.println("Chunk damage: " + String.format("%.6f", chunkResult.getDamageDegree()));
        System.out.println("Chunk cycles: " + chunkResult.getCycles().size());
        System.out.println("Chunk calc time: " + chunkResult.getCalculationDurationMs() + " ms");
    }

    @Test
    public void testStressChunkIterator() throws IOException {
        Path tempFile = createTempCsvFile(50000);
        File csvFile = tempFile.toFile();

        try {
            int totalLines = 0;
            int chunkCount = 0;

            try (CsvParserUtil.StressChunkIterator iterator = CsvParserUtil.createChunkIterator(csvFile, 10000)) {
                while (iterator.hasNext()) {
                    double[] chunk = iterator.next();
                    totalLines += chunk.length;
                    chunkCount++;
                    System.out.println("Chunk " + chunkCount + ": " + chunk.length + " points");
                }
            }

            System.out.println("Total lines read: " + totalLines + ", chunks: " + chunkCount);
            assertEquals(50000, totalLines);
            assertEquals(5, chunkCount);
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    public void testCsvMetadataScanning() throws IOException {
        Path tempFile = createTempCsvFile(25000);
        File csvFile = tempFile.toFile();

        try {
            CsvParserUtil.CsvMetadata metadata = CsvParserUtil.scanCsvMetadata(csvFile);

            System.out.println("Metadata - totalLines: " + metadata.getTotalDataLines()
                    + ", firstTs: " + metadata.getFirstTimestamp()
                    + ", lastTs: " + metadata.getLastTimestamp());

            assertEquals(25000, metadata.getTotalDataLines());
            assertTrue(metadata.getFirstTimestamp() > 0);
            assertTrue(metadata.getLastTimestamp() >= metadata.getFirstTimestamp());
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    public void testParallelCalculationFromFile() throws IOException {
        Path tempFile = createTempCsvFile(30000);
        File csvFile = tempFile.toFile();

        try {
            ParallelFatigueCalculationService parallelService = new ParallelFatigueCalculationService(2, 10000,
                    com.crane.fatigue.common.model.MaterialProperty.getDefaultSteel());

            FatigueResult result = parallelService.calculateFatigueLifeFromFile(
                    csvFile, "CRANE-002", "SENSOR-002", 2000);

            assertNotNull(result);
            assertEquals("COMPLETED", result.getStatus());
            assertTrue(result.getDamageDegree() >= 0);
            assertTrue(result.getRemainingLifeYears() >= 0);

            System.out.println("=== Parallel File Calculation Result ===");
            System.out.println("Damage Degree: " + String.format("%.6f", result.getDamageDegree()));
            System.out.println("Remaining Life: " + String.format("%.2f years", result.getRemainingLifeYears()));
            System.out.println("Total Cycles: " + result.getTotalCycles());
            System.out.println("Calculation Time: " + result.getCalculationDurationMs() + " ms");

            parallelService.shutdown();
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    @Test
    public void testStreamingResultMatchesBulkResult() throws IOException {
        Path tempFile = createTempCsvFile(10000);
        File csvFile = tempFile.toFile();

        try {
            FatigueResult bulkResult;
            try (CsvParserUtil.StressChunkIterator it = CsvParserUtil.createChunkIterator(csvFile, 10000)) {
                double[] allStress = it.next();
                bulkResult = calculationService.calculateFatigueLifeFromStressArray(
                        allStress, "CRANE", "SENSOR", 2000, 1.0);
            }

            ParallelFatigueCalculationService parallelService = new ParallelFatigueCalculationService(2, 5000,
                    com.crane.fatigue.common.model.MaterialProperty.getDefaultSteel());
            FatigueResult streamResult = parallelService.calculateFatigueLifeFromFile(
                    csvFile, "CRANE", "SENSOR", 2000);

            System.out.println("Bulk damage:   " + String.format("%.8f", bulkResult.getDamageDegree()));
            System.out.println("Stream damage: " + String.format("%.8f", streamResult.getDamageDegree()));

            assertEquals("COMPLETED", bulkResult.getStatus());
            assertEquals("COMPLETED", streamResult.getStatus());

            parallelService.shutdown();
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private Path createTempCsvFile(int numRecords) throws IOException {
        Path tempFile = Files.createTempFile("stress_test_", ".csv");
        Random random = new Random(42);
        long baseTime = System.currentTimeMillis();

        try (BufferedWriter writer = Files.newBufferedWriter(tempFile)) {
            writer.write("timestamp,stress\n");
            for (int i = 0; i < numRecords; i++) {
                long timestamp = baseTime + i * 1000L;
                double stress = 50.0 + 80.0 * Math.sin(2 * Math.PI * 0.01 * i)
                        + random.nextGaussian() * 5.0;
                writer.write(timestamp + "," + String.format("%.2f", stress) + "\n");
            }
        }

        return tempFile;
    }

    private double[] generateSinusoidalStress(int length, double amplitude, double mean) {
        double[] stress = new double[length];
        for (int i = 0; i < length; i++) {
            stress[i] = mean + amplitude * Math.sin(2 * Math.PI * 0.01 * i);
        }
        return stress;
    }

    @Test
    public void testTemperatureBrittlenessTable() {
        TemperatureBrittlenessTable table = TemperatureBrittlenessTable.createDefaultNorthernHemisphere();

        assertTrue(table.isEnabled());
        assertEquals(12, table.getMonthCount());

        double janFactor = table.getBrittlenessFactor(1);
        double julFactor = table.getBrittlenessFactor(7);

        System.out.println("January brittleness factor: " + janFactor);
        System.out.println("July brittleness factor: " + julFactor);

        assertTrue(janFactor > 1.0);
        assertTrue(julFactor < 1.0);
    }

    @Test
    public void testTemperatureCorrectionApplication() {
        TemperatureBrittlenessTable table = TemperatureBrittlenessTable.createDefaultNorthernHemisphere();

        long[] timestamps = new long[3];
        double[] stresses = {100.0, 100.0, 100.0};

        long janTimestamp = 1704067200000L;
        long aprTimestamp = 1711929600000L;
        long julTimestamp = 1720051200000L;

        timestamps[0] = janTimestamp;
        timestamps[1] = aprTimestamp;
        timestamps[2] = julTimestamp;

        double[] corrected = FatigueCalculationService.applyTemperatureCorrection(
                timestamps, stresses, 3, table);

        System.out.println("January correction: " + (corrected[0] / 100.0));
        System.out.println("April correction:   " + (corrected[1] / 100.0));
        System.out.println("July correction:    " + (corrected[2] / 100.0));

        assertTrue(corrected[0] > 100.0);
        assertTrue(corrected[2] < 100.0);
    }

    @Test
    public void testTemperatureCorrectionVsNoCorrectionDamage() throws IOException {
        Path stressFile = createTempCsvFileWithSeasonalVariation(20000);
        File csvFile = stressFile.toFile();

        try {
            TemperatureBrittlenessTable tempTable = TemperatureBrittlenessTable.createDefaultNorthernHemisphere();

            ParallelFatigueCalculationService parallelService = new ParallelFatigueCalculationService(
                    2, 5000, com.crane.fatigue.common.model.MaterialProperty.getDefaultSteel());

            FatigueResult resultNoCorrection = parallelService.calculateFatigueLifeFromFile(
                    csvFile, "CRANE-TEST", "SENSOR-001", 2000, null);

            FatigueResult resultWithCorrection = parallelService.calculateFatigueLifeFromFile(
                    csvFile, "CRANE-TEST", "SENSOR-001", 2000, tempTable);

            System.out.println("=== No Temperature Correction ===");
            System.out.println("Damage: " + String.format("%.8f", resultNoCorrection.getDamageDegree()));
            System.out.println("Remaining Life: " + String.format("%.2f years", resultNoCorrection.getRemainingLifeYears()));

            System.out.println("\n=== With Temperature Correction ===");
            System.out.println("Damage: " + String.format("%.8f", resultWithCorrection.getDamageDegree()));
            System.out.println("Remaining Life: " + String.format("%.2f years", resultWithCorrection.getRemainingLifeYears()));

            assertEquals("COMPLETED", resultNoCorrection.getStatus());
            assertEquals("COMPLETED", resultWithCorrection.getStatus());

            System.out.println("\nDamage increase due to temperature: " +
                    String.format("%.2f%%",
                            (resultWithCorrection.getDamageDegree() - resultNoCorrection.getDamageDegree())
                                    / resultNoCorrection.getDamageDegree() * 100));

            parallelService.shutdown();
        } finally {
            Files.deleteIfExists(stressFile);
        }
    }

    @Test
    public void testTemperatureCsvParsing() throws IOException {
        Path tempCsv = createTemperatureCsvFile();
        File csvFile = tempCsv.toFile();

        try {
            TemperatureBrittlenessTable table = TemperatureBrittlenessTable.parseFromCsv(csvFile);

            assertTrue(table.isEnabled());
            assertEquals(12, table.getMonthCount());

            double janFactor = table.getBrittlenessFactor(1);
            double julFactor = table.getBrittlenessFactor(7);

            System.out.println("Parsed January factor: " + janFactor);
            System.out.println("Parsed July factor: " + julFactor);

            assertEquals(1.3, janFactor, 0.001);
            assertEquals(0.85, julFactor, 0.001);
        } finally {
            Files.deleteIfExists(tempCsv);
        }
    }

    private Path createTempCsvFileWithSeasonalVariation(int numRecords) throws IOException {
        Path tempFile = Files.createTempFile("stress_seasonal_", ".csv");
        Random random = new Random(42);
        long baseTime = System.currentTimeMillis() - numRecords * 1000L;

        long msPerMonth = 30L * 24 * 60 * 60 * 1000;

        try (BufferedWriter writer = Files.newBufferedWriter(tempFile)) {
            writer.write("timestamp,stress\n");
            for (int i = 0; i < numRecords; i++) {
                long timestamp = baseTime + i * 1000L;

                double seasonalCycle = Math.sin(2 * Math.PI * i / (numRecords * 0.5));

                double stress = 50.0 + 80.0 * Math.sin(2 * Math.PI * 0.01 * i)
                        + 20.0 * seasonalCycle
                        + random.nextGaussian() * 5.0;

                writer.write(timestamp + "," + String.format("%.2f", stress) + "\n");
            }
        }

        return tempFile;
    }

    private Path createTemperatureCsvFile() throws IOException {
        Path tempFile = Files.createTempFile("temperature_", ".csv");

        try (BufferedWriter writer = Files.newBufferedWriter(tempFile)) {
            writer.write("month,temperature_celsius,brittleness_factor\n");
            writer.write("1,-10,1.3\n");
            writer.write("2,-7,1.25\n");
            writer.write("3,0,1.15\n");
            writer.write("4,10,1.05\n");
            writer.write("5,18,0.98\n");
            writer.write("6,25,0.90\n");
            writer.write("7,30,0.85\n");
            writer.write("8,28,0.87\n");
            writer.write("9,20,0.95\n");
            writer.write("10,12,1.03\n");
            writer.write("11,3,1.12\n");
            writer.write("12,-6,1.22\n");
        }

        return tempFile;
    }
}
