package com.crane.fatigue.common.model;

import java.io.Serializable;

public class RainflowCycle implements Serializable {

    private static final long serialVersionUID = 1L;

    private double stressRange;
    private double meanStress;
    private double count;
    private double startStress;
    private double endStress;

    public RainflowCycle() {
    }

    public RainflowCycle(double stressRange, double meanStress, double count) {
        this.stressRange = stressRange;
        this.meanStress = meanStress;
        this.count = count;
    }

    public RainflowCycle(double stressRange, double meanStress, double count,
                         double startStress, double endStress) {
        this.stressRange = stressRange;
        this.meanStress = meanStress;
        this.count = count;
        this.startStress = startStress;
        this.endStress = endStress;
    }

    public double getStressRange() {
        return stressRange;
    }

    public void setStressRange(double stressRange) {
        this.stressRange = stressRange;
    }

    public double getMeanStress() {
        return meanStress;
    }

    public void setMeanStress(double meanStress) {
        this.meanStress = meanStress;
    }

    public double getCount() {
        return count;
    }

    public void setCount(double count) {
        this.count = count;
    }

    public double getStartStress() {
        return startStress;
    }

    public void setStartStress(double startStress) {
        this.startStress = startStress;
    }

    public double getEndStress() {
        return endStress;
    }

    public void setEndStress(double endStress) {
        this.endStress = endStress;
    }

    public double getStressAmplitude() {
        return stressRange / 2.0;
    }
}
