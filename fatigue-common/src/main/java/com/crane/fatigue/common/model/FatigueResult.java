package com.crane.fatigue.common.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FatigueResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private String taskId;
    private String craneId;
    private String sensorId;
    private double damageDegree;
    private double remainingLifeYears;
    private int totalCycles;
    private List<RainflowCycle> cycles;
    private LocalDateTime calculationTime;
    private long calculationDurationMs;
    private String status;
    private String errorMessage;

    public FatigueResult() {
        this.cycles = new ArrayList<>();
        this.calculationTime = LocalDateTime.now();
        this.status = "PENDING";
    }

    public FatigueResult(String taskId, String craneId, String sensorId) {
        this();
        this.taskId = taskId;
        this.craneId = craneId;
        this.sensorId = sensorId;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getCraneId() {
        return craneId;
    }

    public void setCraneId(String craneId) {
        this.craneId = craneId;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public double getDamageDegree() {
        return damageDegree;
    }

    public void setDamageDegree(double damageDegree) {
        this.damageDegree = damageDegree;
    }

    public double getRemainingLifeYears() {
        return remainingLifeYears;
    }

    public void setRemainingLifeYears(double remainingLifeYears) {
        this.remainingLifeYears = remainingLifeYears;
    }

    public int getTotalCycles() {
        return totalCycles;
    }

    public void setTotalCycles(int totalCycles) {
        this.totalCycles = totalCycles;
    }

    public List<RainflowCycle> getCycles() {
        return cycles;
    }

    public void setCycles(List<RainflowCycle> cycles) {
        this.cycles = cycles;
    }

    public LocalDateTime getCalculationTime() {
        return calculationTime;
    }

    public void setCalculationTime(LocalDateTime calculationTime) {
        this.calculationTime = calculationTime;
    }

    public long getCalculationDurationMs() {
        return calculationDurationMs;
    }

    public void setCalculationDurationMs(long calculationDurationMs) {
        this.calculationDurationMs = calculationDurationMs;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
