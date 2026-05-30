package com.crane.fatigue.common.model;

import java.io.Serializable;

public class MaterialProperty implements Serializable {

    private static final long serialVersionUID = 1L;

    private String materialName;
    private double m;
    private double c;
    private double fatigueLimit;
    private double ultimateTensileStrength;
    private double yieldStrength;

    public MaterialProperty() {
    }

    public MaterialProperty(String materialName, double m, double c) {
        this.materialName = materialName;
        this.m = m;
        this.c = c;
    }

    public MaterialProperty(String materialName, double m, double c,
                            double fatigueLimit, double ultimateTensileStrength,
                            double yieldStrength) {
        this.materialName = materialName;
        this.m = m;
        this.c = c;
        this.fatigueLimit = fatigueLimit;
        this.ultimateTensileStrength = ultimateTensileStrength;
        this.yieldStrength = yieldStrength;
    }

    public static MaterialProperty getDefaultSteel() {
        return new MaterialProperty("Q345_Steel", 3.0, 1.0e12,
                100.0, 470.0, 345.0);
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public double getM() {
        return m;
    }

    public void setM(double m) {
        this.m = m;
    }

    public double getC() {
        return c;
    }

    public void setC(double c) {
        this.c = c;
    }

    public double getFatigueLimit() {
        return fatigueLimit;
    }

    public void setFatigueLimit(double fatigueLimit) {
        this.fatigueLimit = fatigueLimit;
    }

    public double getUltimateTensileStrength() {
        return ultimateTensileStrength;
    }

    public void setUltimateTensileStrength(double ultimateTensileStrength) {
        this.ultimateTensileStrength = ultimateTensileStrength;
    }

    public double getYieldStrength() {
        return yieldStrength;
    }

    public void setYieldStrength(double yieldStrength) {
        this.yieldStrength = yieldStrength;
    }
}
