package com.crane.fatigue.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(scanBasePackages = "com.crane.fatigue")
@EnableAsync
public class FatigueApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(FatigueApiApplication.class, args);
    }
}
