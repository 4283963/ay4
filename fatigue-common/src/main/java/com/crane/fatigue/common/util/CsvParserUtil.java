package com.crane.fatigue.common.util;

import com.crane.fatigue.common.constant.FatigueConstants;
import com.crane.fatigue.common.model.StressTimeSeries;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

public final class CsvParserUtil {

    private CsvParserUtil() {
    }

    public static StressTimeSeries parseCsvFile(File csvFile, String craneId, String sensorId) throws IOException {
        StressTimeSeries timeSeries = new StressTimeSeries(craneId, sensorId);

        try (Reader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(csvFile), StandardCharsets.UTF_8));
             CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT
                     .withFirstRecordAsHeader()
                     .withIgnoreHeaderCase()
                     .withTrim())) {

            for (CSVRecord record : csvParser) {
                long timestamp = parseTimestamp(record);
                double stress = parseStress(record);
                timeSeries.addPoint(timestamp, stress);
            }
        }

        return timeSeries;
    }

    public static CsvMetadata scanCsvMetadata(File csvFile) throws IOException {
        long firstTimestamp = Long.MIN_VALUE;
        long lastTimestamp = Long.MIN_VALUE;
        int totalLines = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                return new CsvMetadata(0, 0, 0);
            }

            String line;
            String firstLine = null;
            String prevLine = null;
            while ((line = reader.readLine()) != null) {
                if (firstLine == null) {
                    firstLine = line;
                }
                prevLine = line;
                totalLines++;
            }

            if (firstLine != null) {
                firstTimestamp = parseTimestampFromLine(firstLine);
            }
            if (prevLine != null) {
                lastTimestamp = parseTimestampFromLine(prevLine);
            }
        }

        return new CsvMetadata(totalLines, firstTimestamp, lastTimestamp);
    }

    public static StressChunkIterator createChunkIterator(File csvFile, int chunkSize) throws IOException {
        return new StressChunkIterator(csvFile, chunkSize);
    }

    public static TimedStressChunkIterator createTimedChunkIterator(File csvFile, int chunkSize) throws IOException {
        return new TimedStressChunkIterator(csvFile, chunkSize);
    }

    public static List<StressTimeSeries.StressPoint> parseCsvChunk(
            InputStream inputStream, int skipLines, int chunkSize) throws IOException {

        List<StressTimeSeries.StressPoint> points = new ArrayList<>(chunkSize);

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

            for (int i = 0; i < skipLines; i++) {
                if (reader.readLine() == null) {
                    return points;
                }
            }

            String line;
            int count = 0;
            while (count < chunkSize && (line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 2) {
                    try {
                        long timestamp = Long.parseLong(parts[0].trim());
                        double stress = Double.parseDouble(parts[1].trim());
                        points.add(new StressTimeSeries.StressPoint(timestamp, stress));
                    } catch (NumberFormatException e) {
                        // skip invalid lines
                    }
                }
                count++;
            }
        }

        return points;
    }

    public static double[] extractStressArray(StressTimeSeries timeSeries) {
        double[] stresses = new double[timeSeries.size()];
        int i = 0;
        for (StressTimeSeries.StressPoint point : timeSeries.getDataPoints()) {
            stresses[i] = point.getStress();
            i++;
        }
        return stresses;
    }

    private static long parseTimestamp(CSVRecord record) {
        try {
            return Long.parseLong(record.get(FatigueConstants.CSV_HEADER_TIMESTAMP));
        } catch (Exception e) {
            try {
                return Long.parseLong(record.get(0));
            } catch (Exception ex) {
                return System.currentTimeMillis();
            }
        }
    }

    private static double parseStress(CSVRecord record) {
        try {
            return Double.parseDouble(record.get(FatigueConstants.CSV_HEADER_STRESS));
        } catch (Exception e) {
            try {
                return Double.parseDouble(record.get(1));
            } catch (Exception ex) {
                return 0.0;
            }
        }
    }

    private static long parseTimestampFromLine(String line) {
        try {
            String[] parts = line.split(",");
            if (parts.length >= 1) {
                return Long.parseLong(parts[0].trim());
            }
        } catch (NumberFormatException e) {
            // ignore
        }
        return 0;
    }

    public static class CsvMetadata {
        private final int totalDataLines;
        private final long firstTimestamp;
        private final long lastTimestamp;

        public CsvMetadata(int totalDataLines, long firstTimestamp, long lastTimestamp) {
            this.totalDataLines = totalDataLines;
            this.firstTimestamp = firstTimestamp;
            this.lastTimestamp = lastTimestamp;
        }

        public int getTotalDataLines() {
            return totalDataLines;
        }

        public long getFirstTimestamp() {
            return firstTimestamp;
        }

        public long getLastTimestamp() {
            return lastTimestamp;
        }
    }

    public static class StressChunkIterator implements Iterator<double[]>, AutoCloseable {

        private final BufferedReader reader;
        private final int chunkSize;
        private double[] nextChunk;
        private boolean closed = false;
        private int totalLinesRead = 0;
        private int chunkIndex = 0;

        private StressChunkIterator(File csvFile, int chunkSize) throws IOException {
            this.chunkSize = chunkSize;
            this.reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8), 65536);
            String header = reader.readLine();
            if (header == null) {
                close();
                throw new IOException("CSV file is empty: " + csvFile.getAbsolutePath());
            }
            this.nextChunk = readNextChunk();
        }

        @Override
        public boolean hasNext() {
            return nextChunk != null && nextChunk.length > 0;
        }

        @Override
        public double[] next() {
            if (nextChunk == null || nextChunk.length == 0) {
                throw new NoSuchElementException("No more chunks available");
            }
            double[] current = nextChunk;
            chunkIndex++;
            try {
                nextChunk = readNextChunk();
            } catch (IOException e) {
                nextChunk = null;
            }
            if (nextChunk == null || nextChunk.length == 0) {
                try {
                    close();
                } catch (Exception e) {
                    // ignore
                }
            }
            return current;
        }

        private double[] readNextChunk() throws IOException {
            double[] buffer = new double[chunkSize];
            int count = 0;
            int overlap = (chunkIndex > 0) ? 1 : 0;

            if (overlap > 0) {
                // Will be set by caller after each chunk, see readNextChunkWithOverlap
            }

            String line;
            while (count < chunkSize && (line = reader.readLine()) != null) {
                int commaIdx = line.indexOf(',');
                if (commaIdx < 0) {
                    continue;
                }
                try {
                    double stress = Double.parseDouble(line.substring(commaIdx + 1).trim());
                    buffer[count++] = stress;
                } catch (NumberFormatException e) {
                    // skip invalid lines
                }
            }

            totalLinesRead += count;

            if (count == 0) {
                return null;
            }

            if (count < chunkSize) {
                double[] trimmed = new double[count];
                System.arraycopy(buffer, 0, trimmed, 0, count);
                return trimmed;
            }

            return buffer;
        }

        public int getChunkIndex() {
            return chunkIndex;
        }

        public int getTotalLinesRead() {
            return totalLinesRead;
        }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                try {
                    reader.close();
                } catch (IOException e) {
                    // ignore
                }
            }
        }
    }

    public static class TimedStressChunk {
        private final long[] timestamps;
        private final double[] stresses;
        private final int length;

        public TimedStressChunk(long[] timestamps, double[] stresses, int length) {
            this.timestamps = timestamps;
            this.stresses = stresses;
            this.length = length;
        }

        public long[] getTimestamps() {
            return timestamps;
        }

        public double[] getStresses() {
            return stresses;
        }

        public int getLength() {
            return length;
        }
    }

    public static class TimedStressChunkIterator implements Iterator<TimedStressChunk>, AutoCloseable {

        private final BufferedReader reader;
        private final int chunkSize;
        private TimedStressChunk nextChunk;
        private boolean closed = false;
        private int totalLinesRead = 0;
        private int chunkIndex = 0;

        private TimedStressChunkIterator(File csvFile, int chunkSize) throws IOException {
            this.chunkSize = chunkSize;
            this.reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8), 65536);
            String header = reader.readLine();
            if (header == null) {
                close();
                throw new IOException("CSV file is empty: " + csvFile.getAbsolutePath());
            }
            this.nextChunk = readNextChunk();
        }

        @Override
        public boolean hasNext() {
            return nextChunk != null && nextChunk.getLength() > 0;
        }

        @Override
        public TimedStressChunk next() {
            if (nextChunk == null || nextChunk.getLength() == 0) {
                throw new NoSuchElementException("No more chunks available");
            }
            TimedStressChunk current = nextChunk;
            chunkIndex++;
            try {
                nextChunk = readNextChunk();
            } catch (IOException e) {
                nextChunk = null;
            }
            if (nextChunk == null || nextChunk.getLength() == 0) {
                try {
                    close();
                } catch (Exception e) {
                    // ignore
                }
            }
            return current;
        }

        private TimedStressChunk readNextChunk() throws IOException {
            long[] timestampBuffer = new long[chunkSize];
            double[] stressBuffer = new double[chunkSize];
            int count = 0;

            String line;
            while (count < chunkSize && (line = reader.readLine()) != null) {
                int commaIdx = line.indexOf(',');
                if (commaIdx < 0) {
                    continue;
                }
                try {
                    long timestamp = Long.parseLong(line.substring(0, commaIdx).trim());
                    double stress = Double.parseDouble(line.substring(commaIdx + 1).trim());
                    timestampBuffer[count] = timestamp;
                    stressBuffer[count] = stress;
                    count++;
                } catch (NumberFormatException e) {
                    // skip invalid lines
                }
            }

            totalLinesRead += count;

            if (count == 0) {
                return null;
            }

            return new TimedStressChunk(timestampBuffer, stressBuffer, count);
        }

        public int getChunkIndex() {
            return chunkIndex;
        }

        public int getTotalLinesRead() {
            return totalLinesRead;
        }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                try {
                    reader.close();
                } catch (IOException e) {
                    // ignore
                }
            }
        }
    }
}
