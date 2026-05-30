package com.crane.fatigue.common.model;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

public class TemperatureBrittlenessTable implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Map<Integer, MonthTemperature> monthTemperatures;
    private boolean enabled;

    public TemperatureBrittlenessTable() {
        this.monthTemperatures = new HashMap<>();
        this.enabled = false;
    }

    public void addMonthTemperature(int month, double temperatureCelsius, double brittlenessFactor) {
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Month must be between 1 and 12");
        }
        monthTemperatures.put(month, new MonthTemperature(month, temperatureCelsius, brittlenessFactor));
        enabled = true;
    }

    public double getBrittlenessFactor(long timestamp) {
        if (!enabled || monthTemperatures.isEmpty()) {
            return 1.0;
        }

        LocalDateTime dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault());
        int month = dateTime.getMonthValue();

        MonthTemperature mt = monthTemperatures.get(month);
        if (mt != null) {
            return mt.getBrittlenessFactor();
        }

        return 1.0;
    }

    public double getBrittlenessFactor(int month) {
        if (!enabled || monthTemperatures.isEmpty()) {
            return 1.0;
        }

        MonthTemperature mt = monthTemperatures.get(month);
        if (mt != null) {
            return mt.getBrittlenessFactor();
        }

        return 1.0;
    }

    public double getTemperatureCelsius(int month) {
        MonthTemperature mt = monthTemperatures.get(month);
        if (mt != null) {
            return mt.getTemperatureCelsius();
        }
        return Double.NaN;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getMonthCount() {
        return monthTemperatures.size();
    }

    public static TemperatureBrittlenessTable createDefaultNorthernHemisphere() {
        TemperatureBrittlenessTable table = new TemperatureBrittlenessTable();
        table.addMonthTemperature(1, -8.0, 1.25);
        table.addMonthTemperature(2, -5.0, 1.18);
        table.addMonthTemperature(3, 3.0, 1.08);
        table.addMonthTemperature(4, 12.0, 1.02);
        table.addMonthTemperature(5, 20.0, 0.98);
        table.addMonthTemperature(6, 26.0, 0.94);
        table.addMonthTemperature(7, 30.0, 0.92);
        table.addMonthTemperature(8, 28.0, 0.93);
        table.addMonthTemperature(9, 22.0, 0.96);
        table.addMonthTemperature(10, 13.0, 1.02);
        table.addMonthTemperature(11, 4.0, 1.08);
        table.addMonthTemperature(12, -5.0, 1.18);
        return table;
    }

    public static TemperatureBrittlenessTable parseFromCsv(File csvFile) throws IOException {
        TemperatureBrittlenessTable table = new TemperatureBrittlenessTable();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8))) {

            String headerLine = reader.readLine();
            if (headerLine == null) {
                throw new IOException("Temperature CSV file is empty");
            }

            String line;
            int lineNum = 1;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                String[] parts = line.split(",");
                if (parts.length < 3) {
                    throw new IOException(String.format(
                            "Invalid temperature CSV at line %d: expected 3 columns, got %d",
                            lineNum, parts.length));
                }

                try {
                    int month = Integer.parseInt(parts[0].trim());
                    double temperature = Double.parseDouble(parts[1].trim());
                    double brittlenessFactor = Double.parseDouble(parts[2].trim());
                    table.addMonthTemperature(month, temperature, brittlenessFactor);
                } catch (NumberFormatException e) {
                    throw new IOException(String.format(
                            "Invalid number format at line %d: %s", lineNum, e.getMessage()), e);
                }
            }
        }

        if (table.getMonthCount() == 0) {
            throw new IOException("No valid temperature data found in CSV");
        }

        return table;
    }

    public static class MonthTemperature implements Serializable {
        private static final long serialVersionUID = 1L;

        private final int month;
        private final double temperatureCelsius;
        private final double brittlenessFactor;

        public MonthTemperature(int month, double temperatureCelsius, double brittlenessFactor) {
            this.month = month;
            this.temperatureCelsius = temperatureCelsius;
            this.brittlenessFactor = brittlenessFactor;
        }

        public int getMonth() {
            return month;
        }

        public double getTemperatureCelsius() {
            return temperatureCelsius;
        }

        public double getBrittlenessFactor() {
            return brittlenessFactor;
        }
    }
}
