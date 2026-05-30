package com.crane.fatigue.api.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "calculation_tasks")
public class CalculationTaskEntity {

    @Id
    @Column(name = "task_id", length = 64)
    private String taskId;

    @Column(name = "crane_id", length = 64, nullable = false)
    private String craneId;

    @Column(name = "sensor_id", length = 64, nullable = false)
    private String sensorId;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "data_points_count")
    private Integer dataPointsCount;

    @Column(name = "status", length = 32)
    private String status;

    @Column(name = "progress")
    private Integer progress;

    @Column(name = "user_id", length = 64)
    private String userId;

    @Column(name = "material_name", length = 128)
    private String materialName;

    @Column(name = "temperature_file_name", length = 255)
    private String temperatureFileName;

    @Column(name = "temperature_file_path", length = 500)
    private String temperatureFilePath;

    @Column(name = "temperature_correction_enabled")
    private Boolean temperatureCorrectionEnabled;

    @Column(name = "submit_time")
    private LocalDateTime submitTime;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (submitTime == null) {
            submitTime = LocalDateTime.now();
        }
        if (progress == null) {
            progress = 0;
        }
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

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Integer getDataPointsCount() {
        return dataPointsCount;
    }

    public void setDataPointsCount(Integer dataPointsCount) {
        this.dataPointsCount = dataPointsCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getProgress() {
        return progress;
    }

    public void setProgress(Integer progress) {
        this.progress = progress;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public String getTemperatureFileName() {
        return temperatureFileName;
    }

    public void setTemperatureFileName(String temperatureFileName) {
        this.temperatureFileName = temperatureFileName;
    }

    public String getTemperatureFilePath() {
        return temperatureFilePath;
    }

    public void setTemperatureFilePath(String temperatureFilePath) {
        this.temperatureFilePath = temperatureFilePath;
    }

    public Boolean getTemperatureCorrectionEnabled() {
        return temperatureCorrectionEnabled;
    }

    public void setTemperatureCorrectionEnabled(Boolean temperatureCorrectionEnabled) {
        this.temperatureCorrectionEnabled = temperatureCorrectionEnabled;
    }

    public LocalDateTime getSubmitTime() {
        return submitTime;
    }

    public void setSubmitTime(LocalDateTime submitTime) {
        this.submitTime = submitTime;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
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
