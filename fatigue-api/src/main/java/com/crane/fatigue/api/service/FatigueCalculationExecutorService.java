package com.crane.fatigue.api.service;

import com.crane.fatigue.api.config.FatigueCalculationConfig;
import com.crane.fatigue.api.entity.CalculationTaskEntity;
import com.crane.fatigue.api.entity.FatigueResultEntity;
import com.crane.fatigue.api.repository.CalculationTaskRepository;
import com.crane.fatigue.api.repository.FatigueResultRepository;
import com.crane.fatigue.common.constant.FatigueConstants;
import com.crane.fatigue.common.model.FatigueResult;
import com.crane.fatigue.common.model.MaterialProperty;
import com.crane.fatigue.common.model.TemperatureBrittlenessTable;
import com.crane.fatigue.common.util.CsvParserUtil;
import com.crane.fatigue.core.service.ParallelFatigueCalculationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class FatigueCalculationExecutorService {

    private static final Logger logger = LoggerFactory.getLogger(FatigueCalculationExecutorService.class);

    private final CalculationTaskRepository taskRepository;
    private final FatigueResultRepository resultRepository;
    private final ParallelFatigueCalculationService calculationService;
    private final FatigueCalculationConfig config;

    @Autowired
    public FatigueCalculationExecutorService(CalculationTaskRepository taskRepository,
                                           FatigueResultRepository resultRepository,
                                           ParallelFatigueCalculationService calculationService,
                                           FatigueCalculationConfig config) {
        this.taskRepository = taskRepository;
        this.resultRepository = resultRepository;
        this.calculationService = calculationService;
        this.config = config;
    }

    @Transactional
    public String submitCalculationTask(String craneId, String sensorId,
                                     MultipartFile stressFile, MultipartFile temperatureFile, String userId) throws IOException {
        String taskId = UUID.randomUUID().toString();

        Path uploadDir = Paths.get("uploads");
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        Path stressFilePath = uploadDir.resolve(taskId + "_stress_" + stressFile.getOriginalFilename());
        stressFile.transferTo(stressFilePath.toFile());

        CalculationTaskEntity task = new CalculationTaskEntity();
        task.setTaskId(taskId);
        task.setCraneId(craneId);
        task.setSensorId(sensorId);
        task.setFileName(stressFile.getOriginalFilename());
        task.setFilePath(stressFilePath.toString());
        task.setFileSize(stressFile.getSize());
        task.setStatus(FatigueConstants.TASK_STATUS_PENDING);
        task.setUserId(userId);
        task.setMaterialName(MaterialProperty.getDefaultSteel().getMaterialName());

        if (temperatureFile != null && !temperatureFile.isEmpty()) {
            Path tempFilePath = uploadDir.resolve(taskId + "_temp_" + temperatureFile.getOriginalFilename());
            temperatureFile.transferTo(tempFilePath.toFile());
            task.setTemperatureFileName(temperatureFile.getOriginalFilename());
            task.setTemperatureFilePath(tempFilePath.toString());
            task.setTemperatureCorrectionEnabled(true);
            logger.info("Temperature correction enabled for task: {}", taskId);
        } else {
            task.setTemperatureCorrectionEnabled(false);
        }

        taskRepository.save(task);

        logger.info("Task submitted: taskId={}, craneId={}, file={}, tempCorrection={}",
                taskId, craneId, stressFile.getOriginalFilename(), task.getTemperatureCorrectionEnabled());

        return taskId;
    }

    @Async
    @Transactional
    public void executeCalculation(String taskId) {
        Optional<CalculationTaskEntity> taskOpt = taskRepository.findByTaskId(taskId);

        if (taskOpt.isEmpty()) {
            logger.warn("Task not found: {}", taskId);
            return;
        }

        CalculationTaskEntity task = taskOpt.get();

        try {
            task.setStatus(FatigueConstants.TASK_STATUS_RUNNING);
            task.setStartTime(LocalDateTime.now());
            task.setProgress(10);
            taskRepository.save(task);

            logger.info("Starting calculation for task: {}", taskId);

            File csvFile = new File(task.getFilePath());
            if (!csvFile.exists()) {
                throw new IOException("CSV file not found: " + task.getFilePath());
            }

            TemperatureBrittlenessTable temperatureTable = null;
            if (Boolean.TRUE.equals(task.getTemperatureCorrectionEnabled())) {
                File tempFile = new File(task.getTemperatureFilePath());
                if (tempFile.exists()) {
                    temperatureTable = TemperatureBrittlenessTable.parseFromCsv(tempFile);
                    logger.info("Loaded temperature table for task: {}, months: {}",
                            taskId, temperatureTable.getMonthCount());
                }
            }

            CsvParserUtil.CsvMetadata metadata = CsvParserUtil.scanCsvMetadata(csvFile);
            int dataPointsCount = metadata.getTotalDataLines();

            task.setProgress(20);
            taskRepository.save(task);

            FatigueResult result = calculationService.calculateFatigueLifeFromFile(
                    csvFile, task.getCraneId(), task.getSensorId(), config.getAnnualWorkingHours(), temperatureTable);

            task.setProgress(90);
            taskRepository.save(task);

            saveFatigueResult(task, result, dataPointsCount, temperatureTable);

            task.setStatus(FatigueConstants.TASK_STATUS_COMPLETED);
            task.setProgress(100);
            task.setEndTime(LocalDateTime.now());
            task.setDataPointsCount(dataPointsCount);
            taskRepository.save(task);

            logger.info("Calculation completed for task: {}, damage={}, remainingLife={}",
                    taskId, result.getDamageDegree(), result.getRemainingLifeYears());

        } catch (Exception e) {
            logger.error("Calculation failed for task: {}", taskId, e);
            task.setStatus(FatigueConstants.TASK_STATUS_FAILED);
            task.setEndTime(LocalDateTime.now());
            task.setErrorMessage(e.getMessage());
            taskRepository.save(task);
        }
    }

    private void saveFatigueResult(CalculationTaskEntity task, FatigueResult result, int dataPointsCount,
                                  TemperatureBrittlenessTable temperatureTable) {
        FatigueResultEntity entity = new FatigueResultEntity();
        entity.setTaskId(task.getTaskId());
        entity.setCraneId(task.getCraneId());
        entity.setSensorId(task.getSensorId());
        entity.setFileName(task.getFileName());
        entity.setDamageDegree(result.getDamageDegree());
        entity.setRemainingLifeYears(result.getRemainingLifeYears());
        entity.setTotalCycles(result.getTotalCycles());
        entity.setDataPointsCount(dataPointsCount);
        entity.setCalculationTime(result.getCalculationTime());
        entity.setCalculationDurationMs(result.getCalculationDurationMs());
        entity.setStatus(result.getStatus());
        entity.setErrorMessage(result.getErrorMessage());
        entity.setMaterialName(task.getMaterialName());
        entity.setAnnualWorkingHours(config.getAnnualWorkingHours());
        entity.setTemperatureCorrectionEnabled(temperatureTable != null && temperatureTable.isEnabled());
        if (temperatureTable != null && temperatureTable.isEnabled()) {
            double avgFactor = 0;
            for (int m = 1; m <= 12; m++) {
                avgFactor += temperatureTable.getBrittlenessFactor(m);
            }
            entity.setAvgBrittlenessFactor(avgFactor / 12.0);
        }

        resultRepository.save(entity);
    }

    public Optional<CalculationTaskEntity> getTaskStatus(String taskId) {
        return taskRepository.findByTaskId(taskId);
    }

    public Optional<FatigueResultEntity> getFatigueResult(String taskId) {
        return resultRepository.findByTaskId(taskId);
    }
}
