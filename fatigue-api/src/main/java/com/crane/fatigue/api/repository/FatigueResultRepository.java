package com.crane.fatigue.api.repository;

import com.crane.fatigue.api.entity.FatigueResultEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FatigueResultRepository extends JpaRepository<FatigueResultEntity, String> {

    Optional<FatigueResultEntity> findByTaskId(String taskId);

    List<FatigueResultEntity> findByCraneId(String craneId);

    List<FatigueResultEntity> findByCraneIdAndSensorId(String craneId, String sensorId);

    List<FatigueResultEntity> findByStatus(String status);

    Page<FatigueResultEntity> findByCraneId(String craneId, Pageable pageable);

    @Query("SELECT f FROM FatigueResultEntity f WHERE f.craneId = :craneId AND f.calculationTime BETWEEN :startTime AND :endTime ORDER BY f.calculationTime DESC")
    List<FatigueResultEntity> findByCraneIdAndTimeRange(
            @Param("craneId") String craneId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT f FROM FatigueResultEntity f WHERE f.status = 'COMPLETED' ORDER BY f.calculationTime DESC")
    Page<FatigueResultEntity> findRecentCompletedResults(Pageable pageable);

    @Query("SELECT AVG(f.remainingLifeYears) FROM FatigueResultEntity f WHERE f.craneId = :craneId AND f.status = 'COMPLETED'")
    Double findAverageRemainingLifeByCraneId(@Param("craneId") String craneId);

    void deleteByTaskId(String taskId);
}
