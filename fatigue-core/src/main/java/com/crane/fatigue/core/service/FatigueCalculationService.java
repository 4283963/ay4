package com.crane.fatigue.core.service;

import com.crane.fatigue.common.constant.FatigueConstants;
import com.crane.fatigue.common.model.*;
import com.crane.fatigue.common.util.CsvParserUtil;
import com.crane.fatigue.core.algorithm.MinerRule;
import com.crane.fatigue.core.algorithm.RainflowCounting;

import java.util.List;

public class FatigueCalculationService {

    private final RainflowCounting rainflowCounting;
    private final MinerRule minerRule;
    private final boolean applyMeanStressCorrection;

    public FatigueCalculationService() {
        this(MaterialProperty.getDefaultSteel(), FatigueConstants.DEFAULT_MIN_STRESS_RANGE, true);
    }

    public FatigueCalculationService(MaterialProperty material) {
        this(material, FatigueConstants.DEFAULT_MIN_STRESS_RANGE, true);
    }

    public FatigueCalculationService(MaterialProperty material, double minStressRange, boolean applyMeanStressCorrection) {
        this.rainflowCounting = new RainflowCounting(minStressRange);
        this.minerRule = new MinerRule(material);
        this.applyMeanStressCorrection = applyMeanStressCorrection;
    }

    public FatigueResult calculateFatigueLife(StressTimeSeries timeSeries) {
        return calculateFatigueLife(timeSeries, FatigueConstants.DEFAULT_HOURS_PER_YEAR);
    }

    public FatigueResult calculateFatigueLife(StressTimeSeries timeSeries, int annualWorkingHours) {
        double[] stressArray = extractStressArray(timeSeries);
        return calculateFatigueLifeFromStressArray(
                stressArray, timeSeries.getCraneId(), timeSeries.getSensorId(), annualWorkingHours,
                estimateDurationHours(timeSeries));
    }

    public FatigueResult calculateFatigueLifeFromStressArray(double[] stressArray,
                                                              String craneId, String sensorId,
                                                              int annualWorkingHours,
                                                              double sampleDurationHours) {
        long startTime = System.currentTimeMillis();

        FatigueResult result = new FatigueResult();
        result.setCraneId(craneId);
        result.setSensorId(sensorId);
        result.setStatus(FatigueConstants.TASK_STATUS_RUNNING);

        try {
            List<RainflowCycle> cycles = rainflowCounting.countCycles(stressArray);
            result.setCycles(cycles);
            result.setTotalCycles(cycles.size());

            double damageDegree = minerRule.calculateDamage(cycles, applyMeanStressCorrection);
            result.setDamageDegree(damageDegree);

            double annualDamageRate = minerRule.calculateAnnualDamageRate(damageDegree, sampleDurationHours);

            if (annualWorkingHours != FatigueConstants.DEFAULT_HOURS_PER_YEAR) {
                annualDamageRate = annualDamageRate * annualWorkingHours / FatigueConstants.DEFAULT_HOURS_PER_YEAR;
            }

            double remainingLife = minerRule.calculateRemainingLife(damageDegree, annualDamageRate);
            result.setRemainingLifeYears(Math.min(remainingLife, 100.0));

            result.setStatus(FatigueConstants.TASK_STATUS_COMPLETED);

        } catch (Exception e) {
            result.setStatus(FatigueConstants.TASK_STATUS_FAILED);
            result.setErrorMessage(e.getMessage());
        }

        long endTime = System.currentTimeMillis();
        result.setCalculationDurationMs(endTime - startTime);

        return result;
    }

    public ChunkDamageResult calculateChunkDamage(double[] stressArray) {
        long startTime = System.currentTimeMillis();

        List<RainflowCycle> cycles = rainflowCounting.countCycles(stressArray);
        double damageDegree = minerRule.calculateDamage(cycles, applyMeanStressCorrection);

        long duration = System.currentTimeMillis() - startTime;

        return new ChunkDamageResult(cycles, damageDegree, duration);
    }

    public ChunkDamageResult calculateChunkDamageWithTemperatureCorrection(
            long[] timestamps, double[] stresses, int length, TemperatureBrittlenessTable tempTable) {

        long startTime = System.currentTimeMillis();

        double[] correctedStresses = applyTemperatureCorrection(timestamps, stresses, length, tempTable);

        List<RainflowCycle> cycles = rainflowCounting.countCycles(correctedStresses);
        double damageDegree = minerRule.calculateDamage(cycles, applyMeanStressCorrection);

        long duration = System.currentTimeMillis() - startTime;

        return new ChunkDamageResult(cycles, damageDegree, duration);
    }

    public static double[] applyTemperatureCorrection(
            long[] timestamps, double[] stresses, int length, TemperatureBrittlenessTable tempTable) {

        if (tempTable == null || !tempTable.isEnabled()) {
            if (length == stresses.length) {
                return stresses;
            }
            double[] trimmed = new double[length];
            System.arraycopy(stresses, 0, trimmed, 0, length);
            return trimmed;
        }

        double[] corrected = new double[length];
        for (int i = 0; i < length; i++) {
            double brittlenessFactor = tempTable.getBrittlenessFactor(timestamps[i]);
            corrected[i] = stresses[i] * brittlenessFactor;
        }

        return corrected;
    }

    public List<RainflowCycle> performRainflowCounting(double[] stressSeries) {
        return rainflowCounting.countCycles(stressSeries);
    }

    public double calculateDamageDegree(List<RainflowCycle> cycles) {
        return minerRule.calculateDamage(cycles, applyMeanStressCorrection);
    }

    public double calculateRemainingLife(double currentDamage, double annualDamageRate) {
        return minerRule.calculateRemainingLife(currentDamage, annualDamageRate);
    }

    private double[] extractStressArray(StressTimeSeries timeSeries) {
        List<StressTimeSeries.StressPoint> points = timeSeries.getDataPoints();
        double[] stresses = new double[points.size()];

        for (int i = 0; i < points.size(); i++) {
            stresses[i] = points.get(i).getStress();
        }

        return stresses;
    }

    private double estimateDurationHours(StressTimeSeries timeSeries) {
        List<StressTimeSeries.StressPoint> points = timeSeries.getDataPoints();

        if (points.size() < 2) {
            return 1.0;
        }

        long startTime = points.get(0).getTimestamp();
        long endTime = points.get(points.size() - 1).getTimestamp();
        long durationMs = endTime - startTime;

        if (durationMs <= 0) {
            return 1.0;
        }

        return durationMs / (1000.0 * 60.0 * 60.0);
    }

    public static class ChunkDamageResult {
        private final List<RainflowCycle> cycles;
        private final double damageDegree;
        private final long calculationDurationMs;

        public ChunkDamageResult(List<RainflowCycle> cycles, double damageDegree, long calculationDurationMs) {
            this.cycles = cycles;
            this.damageDegree = damageDegree;
            this.calculationDurationMs = calculationDurationMs;
        }

        public List<RainflowCycle> getCycles() {
            return cycles;
        }

        public double getDamageDegree() {
            return damageDegree;
        }

        public long getCalculationDurationMs() {
            return calculationDurationMs;
        }
    }
}
