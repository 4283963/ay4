package com.crane.fatigue.api.config;

import com.crane.fatigue.common.model.MaterialProperty;
import com.crane.fatigue.core.service.ParallelFatigueCalculationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FatigueCalculationConfig {

    @Value("${fatigue.calculation.parallel-threads:4}")
    private int parallelThreads;

    @Value("${fatigue.calculation.chunk-size:100000}")
    private int chunkSize;

    @Value("${fatigue.calculation.min-stress-range:1.0}")
    private double minStressRange;

    @Value("${fatigue.calculation.apply-mean-stress-correction:true}")
    private boolean applyMeanStressCorrection;

    @Value("${fatigue.calculation.annual-working-hours:2000}")
    private int annualWorkingHours;

    @Bean
    public ParallelFatigueCalculationService parallelFatigueCalculationService() {
        return new ParallelFatigueCalculationService(
                parallelThreads,
                chunkSize,
                MaterialProperty.getDefaultSteel()
        );
    }

    @Bean
    public MaterialProperty defaultMaterialProperty() {
        return MaterialProperty.getDefaultSteel();
    }

    public int getParallelThreads() {
        return parallelThreads;
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public double getMinStressRange() {
        return minStressRange;
    }

    public boolean isApplyMeanStressCorrection() {
        return applyMeanStressCorrection;
    }

    public int getAnnualWorkingHours() {
        return annualWorkingHours;
    }
}
