package com.crane.fatigue.common.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class CalculationTask implements Serializable {

    private static final long serialVersionUID = 1L;

    private String taskId;
    private String craneId;
    private String sensorId;
    private String fileName;
    private String filePath;
    private String status;
    private LocalDateTime submitTime;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int progress;
    private String userId;
    private MaterialProperty materialProperty;

    public CalculationTask() {
        this.submitTime = LocalDateTime.now();
        this.status = "PENDING";
        this.progress = 0;
    }

    public CalculationTask(String taskId, String craneId, String sensorId) {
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public MaterialProperty getMaterialProperty() {
        return materialProperty;
    }

    public void setMaterialProperty(MaterialProperty materialProperty) {
        this.materialProperty = materialProperty;
    }
}
