package com.crane.fatigue.core.algorithm;

import com.crane.fatigue.common.model.RainflowCycle;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class RainflowCounting {

    private final double minStressRange;

    public RainflowCounting() {
        this(1.0);
    }

    public RainflowCounting(double minStressRange) {
        this.minStressRange = minStressRange;
    }

    public List<RainflowCycle> countCycles(double[] stressSeries) {
        if (stressSeries == null || stressSeries.length < 4) {
            return countSimpleCycles(stressSeries);
        }

        List<Double> extrema = extractExtrema(stressSeries);

        if (extrema.size() < 4) {
            return countSimpleCycles(extrema);
        }

        return astmRainflow(extrema);
    }

    private List<Double> extractExtrema(double[] stressSeries) {
        List<Double> extrema = new ArrayList<>();

        if (stressSeries.length == 0) {
            return extrema;
        }

        extrema.add(stressSeries[0]);

        for (int i = 1; i < stressSeries.length - 1; i++) {
            double prev = stressSeries[i - 1];
            double curr = stressSeries[i];
            double next = stressSeries[i + 1];

            boolean isPeak = curr > prev && curr >= next;
            boolean isValley = curr < prev && curr <= next;

            if (isPeak || isValley) {
                double lastExtreme = extrema.get(extrema.size() - 1);
                if (Math.abs(curr - lastExtreme) >= minStressRange / 2.0) {
                    extrema.add(curr);
                }
            }
        }

        extrema.add(stressSeries[stressSeries.length - 1]);

        return extrema;
    }

    private List<RainflowCycle> astmRainflow(List<Double> extrema) {
        List<RainflowCycle> cycles = new ArrayList<>();
        LinkedList<Double> points = new LinkedList<>(extrema);

        boolean foundCycle = true;
        while (foundCycle && points.size() >= 4) {
            foundCycle = false;

            for (int i = 0; i <= points.size() - 4; i++) {
                double s0 = points.get(i);
                double s1 = points.get(i + 1);
                double s2 = points.get(i + 2);
                double s3 = points.get(i + 3);

                double range1 = Math.abs(s1 - s0);
                double range2 = Math.abs(s2 - s1);
                double range3 = Math.abs(s3 - s2);

                if (range2 >= range1 && range2 >= range3) {
                    double meanStress = (s1 + s2) / 2.0;

                    if (range2 >= minStressRange) {
                        cycles.add(new RainflowCycle(range2, meanStress, 1.0, s1, s2));
                    }

                    points.remove(i + 1);
                    points.remove(i + 1);
                    foundCycle = true;
                    break;
                }
            }
        }

        for (int i = 0; i < points.size() - 1; i++) {
            double stressRange = Math.abs(points.get(i + 1) - points.get(i));
            if (stressRange >= minStressRange) {
                double meanStress = (points.get(i) + points.get(i + 1)) / 2.0;
                cycles.add(new RainflowCycle(stressRange, meanStress, 0.5, points.get(i), points.get(i + 1)));
            }
        }

        return cycles;
    }

    private List<RainflowCycle> countSimpleCycles(double[] stressSeries) {
        List<RainflowCycle> cycles = new ArrayList<>();
        if (stressSeries == null || stressSeries.length < 2) {
            return cycles;
        }

        for (int i = 0; i < stressSeries.length - 1; i++) {
            double stressRange = Math.abs(stressSeries[i + 1] - stressSeries[i]);
            if (stressRange >= minStressRange) {
                double meanStress = (stressSeries[i] + stressSeries[i + 1]) / 2.0;
                cycles.add(new RainflowCycle(stressRange, meanStress, 0.5, stressSeries[i], stressSeries[i + 1]));
            }
        }

        return cycles;
    }

    private List<RainflowCycle> countSimpleCycles(List<Double> extrema) {
        List<RainflowCycle> cycles = new ArrayList<>();
        if (extrema == null || extrema.size() < 2) {
            return cycles;
        }

        for (int i = 0; i < extrema.size() - 1; i++) {
            double stressRange = Math.abs(extrema.get(i + 1) - extrema.get(i));
            if (stressRange >= minStressRange) {
                double meanStress = (extrema.get(i) + extrema.get(i + 1)) / 2.0;
                cycles.add(new RainflowCycle(stressRange, meanStress, 0.5, extrema.get(i), extrema.get(i + 1)));
            }
        }

        return cycles;
    }
}
