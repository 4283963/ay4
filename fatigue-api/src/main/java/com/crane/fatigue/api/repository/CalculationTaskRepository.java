package com.crane.fatigue.api.repository;

import com.crane.fatigue.api.entity.CalculationTaskEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CalculationTaskRepository extends JpaRepository<CalculationTaskEntity, String> {

    Optional<CalculationTaskEntity> findByTaskId(String taskId);

    List<CalculationTaskEntity> findByStatus(String status);

    List<CalculationTaskEntity> findByCraneId(String craneId);

    Page<CalculationTaskEntity> findByStatus(String status, Pageable pageable);

    @Query("SELECT t FROM CalculationTaskEntity t WHERE t.status IN ('PENDING', 'RUNNING') ORDER BY t.submitTime ASC")
    List<CalculationTaskEntity> findPendingAndRunningTasks();

    @Query("SELECT t FROM CalculationTaskEntity t WHERE t.status = 'PENDING' ORDER BY t.submitTime ASC")
    List<CalculationTaskEntity> findPendingTasksOrderBySubmitTime();

    @Query("SELECT COUNT(t) FROM CalculationTaskEntity t WHERE t.status = :status")
    long countByStatus(@Param("status") String status);

    @Modifying
    @Query("UPDATE CalculationTaskEntity t SET t.status = :status, t.progress = :progress WHERE t.taskId = :taskId")
    int updateTaskStatusAndProgress(@Param("taskId") String taskId,
                                     @Param("status") String status,
                                     @Param("progress") int progress);

    @Modifying
    @Query("UPDATE CalculationTaskEntity t SET t.status = :status, t.endTime = :endTime, t.errorMessage = :errorMessage WHERE t.taskId = :taskId")
    int updateTaskCompleted(@Param("taskId") String taskId,
                            @Param("status") String status,
                            @Param("endTime") LocalDateTime endTime,
                            @Param("errorMessage") String errorMessage);

    @Query("SELECT t FROM CalculationTaskEntity t WHERE t.submitTime BETWEEN :startTime AND :endTime ORDER BY t.submitTime DESC")
    List<CalculationTaskEntity> findBySubmitTimeRange(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);
}
