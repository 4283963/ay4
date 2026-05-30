package com.crane.fatigue.api.service;

import com.crane.fatigue.api.entity.CalculationTaskEntity;
import com.crane.fatigue.api.repository.CalculationTaskRepository;
import com.crane.fatigue.common.constant.FatigueConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TaskSchedulerService {

    private static final Logger logger = LoggerFactory.getLogger(TaskSchedulerService.class);

    private final CalculationTaskRepository taskRepository;
    private final FatigueCalculationExecutorService calculationExecutorService;

    @Autowired
    public TaskSchedulerService(CalculationTaskRepository taskRepository,
                              FatigueCalculationExecutorService calculationExecutorService) {
        this.taskRepository = taskRepository;
        this.calculationExecutorService = calculationExecutorService;
    }

    @Scheduled(fixedDelay = 5000)
    public void processPendingTasks() {
        List<CalculationTaskEntity> runningTasks = taskRepository.findByStatus(FatigueConstants.TASK_STATUS_RUNNING);

        if (runningTasks.size() >= 2) {
            return;
        }

        List<CalculationTaskEntity> pendingTasks = taskRepository.findPendingTasksOrderBySubmitTime();

        for (CalculationTaskEntity task : pendingTasks) {
            List<CalculationTaskEntity> currentRunningTasks = taskRepository.findByStatus(FatigueConstants.TASK_STATUS_RUNNING);
            if (currentRunningTasks.size() >= 2) {
                break;
            }

            logger.info("Scheduling task for execution: {}", task.getTaskId());
            calculationExecutorService.executeCalculation(task.getTaskId());
        }
    }

    @Scheduled(cron = "0 0 * * * ?")
    public void cleanupOldTasks() {
        logger.info("Daily task cleanup started");
    }

    public long getPendingTaskCount() {
        return taskRepository.countByStatus(FatigueConstants.TASK_STATUS_PENDING);
    }

    public long getRunningTaskCount() {
        return taskRepository.countByStatus(FatigueConstants.TASK_STATUS_RUNNING);
    }
}
