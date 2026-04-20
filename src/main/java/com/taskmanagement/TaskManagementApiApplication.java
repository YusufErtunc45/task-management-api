package com.taskmanagement;

import com.taskmanagement.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Task Management API — Spring Boot 3 entry point.
 * <p>
 * API documentation (OpenAPI 3) is exposed by SpringDoc; open {@code /swagger-ui.html}
 * when the application is running to explore endpoints interactively.
 * </p>
 */
@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
@EnableScheduling
public class TaskManagementApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskManagementApiApplication.class, args);
    }
}
