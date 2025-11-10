package com.example.lab8;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Lab8Application implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(Lab8Application.class);

    public static void main(String[] args) {
        SpringApplication.run(Lab8Application.class, args);
    }

    @Override
    public void run(String... args) {
        log.info("Spring Boot REST Server running on http://localhost:8080");
    }
}
