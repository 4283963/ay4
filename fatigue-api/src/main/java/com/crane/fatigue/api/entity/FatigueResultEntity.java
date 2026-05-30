package com.crane.fatigue.api.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "fatigue_results")
public class FatigueResultEntity {

    @Id
    @Column(name = "task_id", length = 64)
    private String taskId;

    @Column(name = "crane_id", length = 64, nullable = false)
    private String craneId;

    @Column(name = "sensor_id", length = 64, nullable = false)
    private String sensorId;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "damage_degree")
    private Double damageDegree;

    @Column(name = "remaining_life_years")
    private Double remainingLifeYears;

    @Column(name = "total_cycles")
    private Integer totalCycles;

    @Column(name = "data_points_count")
    private Integer dataPointsCount;

    @Column(name = "calculation_time")
    private LocalDateTime calculationTime;

    @Column(name = "calculation_duration_ms")
    private Long calculationDurationMs;

    @Column(name = "status", length = 32)
    private String status;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;

    @Column(name = "material_name", length = 128)
    private String materialName;

    @Column(name = "annual_working_hours")
    private Integer annualWorkingHours;

    @Column(name = "temperature_correction_enabled")
    private Boolean temperatureCorrectionEnabled;

    @Column(name = "avg_brittleness_factor")
    private Double avgBrittlenessFactor;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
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

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Double getDamageDegree() {
        return damageDegree;
    }

    public void setDamageDegree(Double damageDegree) {
        this.damageDegree = damageDegree;
    }

    public Double getRemainingLifeYears() {
        return remainingLifeYears;
    }

    public void setRemainingLifeYears(Double remainingLifeYears) {
        this.remainingLifeYears = remainingLifeYears;
    }

    public Integer getTotalCycles() {
        return totalCycles;
    }

    public void setTotalCycles(Integer totalCycles) {
        this.totalCycles = totalCycles;
    }

    public Integer getDataPointsCount() {
        return dataPointsCount;
    }

    public void setDataPointsCount(Integer dataPointsCount) {
        this.dataPointsCount = dataPointsCount;
    }

    public LocalDateTime getCalculationTime() {
        return calculationTime;
    }

    public void setCalculationTime(LocalDateTime calculationTime) {
        this.calculationTime = calculationTime;
    }

    public Long getCalculationDurationMs() {
        return calculationDurationMs;
    }

    public void setCalculationDurationMs(Long calculationDurationMs) {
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

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public Integer getAnnualWorkingHours() {
        return annualWorkingHours;
    }

    public void setAnnualWorkingHours(Integer annualWorkingHours) {
        this.annualWorkingHours = annualWorkingHours;
    }

    public Boolean getTemperatureCorrectionEnabled() {
        return temperatureCorrectionEnabled;
    }

    public void setTemperatureCorrectionEnabled(Boolean temperatureCorrectionEnabled) {
        this.temperatureCorrectionEnabled = temperatureCorrectionEnabled;
    }

    public Double getAvgBrittlenessFactor() {
        return avgBrittlenessFactor;
    }

    public void setAvgBrittlenessFactor(Double avgBrittlenessFactor) {
        this.avgBrittlenessFactor = avgBrittlenessFactor;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
