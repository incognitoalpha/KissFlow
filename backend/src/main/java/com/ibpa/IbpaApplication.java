package com.ibpa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class IbpaApplication {
    public static void main(String[] args) {
        SpringApplication.run(IbpaApplication.class, args);
    }
}
