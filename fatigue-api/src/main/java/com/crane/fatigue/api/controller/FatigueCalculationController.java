package com.crane.fatigue.api.controller;

import com.crane.fatigue.api.entity.CalculationTaskEntity;
import com.crane.fatigue.api.entity.FatigueResultEntity;
import com.crane.fatigue.api.repository.FatigueResultRepository;
import com.crane.fatigue.api.service.FatigueCalculationExecutorService;
import com.crane.fatigue.api.service.TaskSchedulerService;
import com.crane.fatigue.common.constant.FatigueConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/fatigue")
public class FatigueCalculationController {

    private final FatigueCalculationExecutorService calculationService;
    private final FatigueResultRepository resultRepository;
    private final TaskSchedulerService schedulerService;

    @Autowired
    public FatigueCalculationController(FatigueCalculationExecutorService calculationService,
                                       FatigueResultRepository resultRepository,
                                       TaskSchedulerService schedulerService) {
        this.calculationService = calculationService;
        this.resultRepository = resultRepository;
        this.schedulerService = schedulerService;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadStressData(
            @RequestParam("craneId") String craneId,
            @RequestParam("sensorId") String sensorId,
            @RequestParam("stressFile") MultipartFile stressFile,
            @RequestParam(value = "temperatureFile", required = false) MultipartFile temperatureFile,
            @RequestParam(value = "userId", required = false, defaultValue = "anonymous") String userId) {

        Map<String, Object> response = new HashMap<>();

        try {
            if (stressFile.isEmpty()) {
                response.put("success", false);
                response.put("message", "Stress file is empty");
                return ResponseEntity.badRequest().body(response);
            }

            if (stressFile.getSize() > FatigueConstants.MAX_FILE_SIZE) {
                response.put("success", false);
                response.put("message", "File size exceeds maximum limit (500MB)");
                return ResponseEntity.badRequest().body(response);
            }

            String taskId = calculationService.submitCalculationTask(
                    craneId, sensorId, stressFile, temperatureFile, userId);

            response.put("success", true);
            response.put("taskId", taskId);
            response.put("message", "Task submitted successfully");
            response.put("stressFileName", stressFile.getOriginalFilename());
            response.put("stressFileSize", stressFile.getSize());
            response.put("temperatureCorrectionEnabled", temperatureFile != null && !temperatureFile.isEmpty());

            if (temperatureFile != null && !temperatureFile.isEmpty()) {
                response.put("temperatureFileName", temperatureFile.getOriginalFilename());
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to process file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/task/{taskId}/status")
    public ResponseEntity<Map<String, Object>> getTaskStatus(@PathVariable String taskId) {
        Map<String, Object> response = new HashMap<>();

        Optional<CalculationTaskEntity> taskOpt = calculationService.getTaskStatus(taskId);

        if (taskOpt.isEmpty()) {
            response.put("success", false);
            response.put("message", "Task not found");
            return ResponseEntity.notFound().build();
        }

        CalculationTaskEntity task = taskOpt.get();
        response.put("success", true);
        response.put("taskId", task.getTaskId());
        response.put("craneId", task.getCraneId());
        response.put("sensorId", task.getSensorId());
        response.put("fileName", task.getFileName());
        response.put("status", task.getStatus());
        response.put("progress", task.getProgress());
        response.put("submitTime", task.getSubmitTime());
        response.put("startTime", task.getStartTime());
        response.put("endTime", task.getEndTime());
        response.put("temperatureCorrectionEnabled", task.getTemperatureCorrectionEnabled());

        if (task.getTemperatureCorrectionEnabled() != null && task.getTemperatureCorrectionEnabled()) {
            response.put("temperatureFileName", task.getTemperatureFileName());
        }

        if (FatigueConstants.TASK_STATUS_COMPLETED.equals(task.getStatus())) {
            Optional<FatigueResultEntity> resultOpt = calculationService.getFatigueResult(taskId);
            resultOpt.ifPresent(result -> {
                response.put("damageDegree", result.getDamageDegree());
                response.put("remainingLifeYears", result.getRemainingLifeYears());
                response.put("totalCycles", result.getTotalCycles());
                response.put("calculationDurationMs", result.getCalculationDurationMs());
                response.put("temperatureCorrectionEnabled", result.getTemperatureCorrectionEnabled());
                response.put("avgBrittlenessFactor", result.getAvgBrittlenessFactor());
            });
        }

        if (FatigueConstants.TASK_STATUS_FAILED.equals(task.getStatus())) {
            response.put("errorMessage", task.getErrorMessage());
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/result/{taskId}")
    public ResponseEntity<Map<String, Object>> getFatigueResult(@PathVariable String taskId) {
        Map<String, Object> response = new HashMap<>();

        Optional<FatigueResultEntity> resultOpt = calculationService.getFatigueResult(taskId);

        if (resultOpt.isEmpty()) {
            response.put("success", false);
            response.put("message", "Result not found");
            return ResponseEntity.notFound().build();
        }

        FatigueResultEntity result = resultOpt.get();
        response.put("success", true);
        response.put("taskId", result.getTaskId());
        response.put("craneId", result.getCraneId());
        response.put("sensorId", result.getSensorId());
        response.put("fileName", result.getFileName());
        response.put("damageDegree", result.getDamageDegree());
        response.put("remainingLifeYears", result.getRemainingLifeYears());
        response.put("totalCycles", result.getTotalCycles());
        response.put("dataPointsCount", result.getDataPointsCount());
        response.put("calculationTime", result.getCalculationTime());
        response.put("calculationDurationMs", result.getCalculationDurationMs());
        response.put("status", result.getStatus());
        response.put("materialName", result.getMaterialName());
        response.put("annualWorkingHours", result.getAnnualWorkingHours());
        response.put("temperatureCorrectionEnabled", result.getTemperatureCorrectionEnabled());
        response.put("avgBrittlenessFactor", result.getAvgBrittlenessFactor());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/results")
    public ResponseEntity<Page<FatigueResultEntity>> getResults(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        Page<FatigueResultEntity> results = resultRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        return ResponseEntity.ok(results);
    }

    @GetMapping("/results/crane/{craneId}")
    public ResponseEntity<Page<FatigueResultEntity>> getResultsByCraneId(
            @PathVariable String craneId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        Page<FatigueResultEntity> results = resultRepository.findByCraneId(
                craneId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "calculationTime")));

        return ResponseEntity.ok(results);
    }

    @GetMapping("/crane/{craneId}/stats")
    public ResponseEntity<Map<String, Object>> getCraneStats(@PathVariable String craneId) {
        Map<String, Object> stats = new HashMap<>();

        Double avgRemainingLife = resultRepository.findAverageRemainingLifeByCraneId(craneId);
        stats.put("averageRemainingLifeYears", avgRemainingLife != null ? avgRemainingLife : 0);

        return ResponseEntity.ok(stats);
    }

    @GetMapping("/queue/stats")
    public ResponseEntity<Map<String, Object>> getQueueStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("pendingTasks", schedulerService.getPendingTaskCount());
        stats.put("runningTasks", schedulerService.getRunningTaskCount());
        return ResponseEntity.ok(stats);
    }
}
