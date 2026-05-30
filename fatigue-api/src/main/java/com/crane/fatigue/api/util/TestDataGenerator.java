package com.crane.fatigue.api.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Random;

public class TestDataGenerator {

    public static void generateStressTimeSeriesCsv(String filePath, int numRecords) throws IOException {
        Path path = Paths.get(filePath);
        Path parentDir = path.getParent();
        if (parentDir != null && !Files.exists(parentDir)) {
            Files.createDirectories(parentDir);
        }

        Random random = new Random(42);
        long baseTime = System.currentTimeMillis() - numRecords * 1000L;

        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            writer.write("timestamp,stress\n");

            double baseStress = 50.0;
            double amplitude = 80.0;
            double frequency1 = 0.01;
            double frequency2 = 0.001;

            for (int i = 0; i < numRecords; i++) {
                long timestamp = baseTime + i * 1000L;

                double noise = random.nextGaussian() * 5.0;
                double stress = baseStress
                        + amplitude * Math.sin(2 * Math.PI * frequency1 * i)
                        + amplitude * 0.5 * Math.sin(2 * Math.PI * frequency2 * i)
                        + noise;

                if (i % 1000 < 100) {
                    stress += 60.0;
                }

                writer.write(timestamp + "," + String.format("%.2f", stress) + "\n");

                if (i % 100000 == 0 && i > 0) {
                    writer.flush();
                }
            }
        }
    }

    public static void main(String[] args) throws IOException {
        String outputPath = "test_data/stress_sample_100k.csv";
        generateStressTimeSeriesCsv(outputPath, 100000);
        System.out.println("Generated test data: " + outputPath);

        outputPath = "test_data/stress_sample_500k.csv";
        generateStressTimeSeriesCsv(outputPath, 500000);
        System.out.println("Generated test data: " + outputPath);

        outputPath = "test_data/stress_sample_1M.csv";
        generateStressTimeSeriesCsv(outputPath, 1000000);
        System.out.println("Generated test data: " + outputPath);
    }
}
