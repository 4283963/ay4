package com.crane.fatigue.core.algorithm;

import com.crane.fatigue.common.model.MaterialProperty;
import com.crane.fatigue.common.model.RainflowCycle;

import java.util.List;

public class MinerRule {

    private final double m;
    private final double c;
    private final double fatigueLimit;
    private final double uts;

    public MinerRule(double m, double c) {
        this(m, c, 0.0, Double.MAX_VALUE);
    }

    public MinerRule(double m, double c, double fatigueLimit, double uts) {
        this.m = m;
        this.c = c;
        this.fatigueLimit = fatigueLimit;
        this.uts = uts;
    }

    public MinerRule(MaterialProperty material) {
        this(material.getM(), material.getC(),
                material.getFatigueLimit(), material.getUltimateTensileStrength());
    }

    public double calculateDamage(List<RainflowCycle> cycles) {
        return calculateDamage(cycles, false);
    }

    public double calculateDamage(List<RainflowCycle> cycles, boolean applyMeanStressCorrection) {
        double totalDamage = 0.0;

        for (RainflowCycle cycle : cycles) {
            double stressAmplitude = cycle.getStressAmplitude();
            double meanStress = cycle.getMeanStress();
            double count = cycle.getCount();

            double correctedStressAmplitude = stressAmplitude;
            if (applyMeanStressCorrection) {
                correctedStressAmplitude = applyGoodmanCorrection(stressAmplitude, meanStress);
            }

            if (correctedStressAmplitude > fatigueLimit && correctedStressAmplitude < uts) {
                double allowableCycles = calculateAllowableCycles(correctedStressAmplitude * 2);
                if (allowableCycles > 0) {
                    totalDamage += count / allowableCycles;
                }
            }
        }

        return totalDamage;
    }

    public double applyGoodmanCorrection(double stressAmplitude, double meanStress) {
        if (meanStress >= uts) {
            return Double.MAX_VALUE;
        }

        if (meanStress <= 0) {
            return stressAmplitude;
        }

        double denominator = 1.0 - (meanStress / uts);
        if (denominator <= 0) {
            return Double.MAX_VALUE;
        }

        return stressAmplitude / denominator;
    }

    public double applyGerberCorrection(double stressAmplitude, double meanStress) {
        if (meanStress >= uts) {
            return Double.MAX_VALUE;
        }

        if (meanStress <= 0) {
            return stressAmplitude;
        }

        double ratio = meanStress / uts;
        double denominator = 1.0 - ratio * ratio;
        if (denominator <= 0) {
            return Double.MAX_VALUE;
        }

        return stressAmplitude / denominator;
    }

    public double calculateAllowableCycles(double stressRange) {
        if (stressRange <= 0) {
            return Double.MAX_VALUE;
        }

        return c / Math.pow(stressRange, m);
    }

    public double calculateStressRange(double cycles) {
        if (cycles <= 0) {
            return Double.MAX_VALUE;
        }

        return Math.pow(c / cycles, 1.0 / m);
    }

    public double calculateRemainingLife(double damage, double annualDamageRate) {
        if (damage >= 1.0) {
            return 0.0;
        }

        if (annualDamageRate <= 0) {
            return Double.POSITIVE_INFINITY;
        }

        return (1.0 - damage) / annualDamageRate;
    }

    public double calculateAnnualDamageRate(double sampleDamage, double sampleDurationHours) {
        if (sampleDurationHours <= 0) {
            return 0.0;
        }
        double hoursPerYear = 2000.0;
        return sampleDamage * (hoursPerYear / sampleDurationHours);
    }

    public double getM() {
        return m;
    }

    public double getC() {
        return c;
    }

    public double getFatigueLimit() {
        return fatigueLimit;
    }

    public double getUts() {
        return uts;
    }
}
