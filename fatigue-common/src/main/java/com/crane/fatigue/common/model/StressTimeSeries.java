package com.crane.fatigue.common.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class StressTimeSeries implements Serializable {

    private static final long serialVersionUID = 1L;

    private String craneId;
    private String sensorId;
    private List<StressPoint> dataPoints;

    public StressTimeSeries() {
        this.dataPoints = new ArrayList<>();
    }

    public StressTimeSeries(String craneId, String sensorId) {
        this.craneId = craneId;
        this.sensorId = sensorId;
        this.dataPoints = new ArrayList<>();
    }

    public void addPoint(long timestamp, double stress) {
        dataPoints.add(new StressPoint(timestamp, stress));
    }

    public void addAll(List<StressPoint> points) {
        dataPoints.addAll(points);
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

    public List<StressPoint> getDataPoints() {
        return dataPoints;
    }

    public void setDataPoints(List<StressPoint> dataPoints) {
        this.dataPoints = dataPoints;
    }

    public int size() {
        return dataPoints.size();
    }

    public static class StressPoint implements Serializable {
        private static final long serialVersionUID = 1L;
        private long timestamp;
        private double stress;

        public StressPoint() {
        }

        public StressPoint(long timestamp, double stress) {
            this.timestamp = timestamp;
            this.stress = stress;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(long timestamp) {
            this.timestamp = timestamp;
        }

        public double getStress() {
            return stress;
        }

        public void setStress(double stress) {
            this.stress = stress;
        }
    }
}
