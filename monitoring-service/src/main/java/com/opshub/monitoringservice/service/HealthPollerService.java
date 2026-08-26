package com.opshub.monitoringservice.service;

import com.opshub.monitoringservice.config.MonitoringProperties;
import com.opshub.monitoringservice.domain.HealthCheck;
import com.opshub.monitoringservice.repository.HealthCheckRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class HealthPollerService {

    private static final Logger log = LoggerFactory.getLogger(HealthPollerService.class);

    private final HealthCheckRepository healthCheckRepository;
    private final RestTemplate restTemplate;
    private final MonitoringProperties monitoringProperties;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        log.info("Application ready. Executing initial health check polling...");
        pollAllServices();
    }

    @Scheduled(fixedRateString = "${app.monitoring.poll-interval-ms:30000}", initialDelay = 10000)
    public void scheduledPoll() {
        log.debug("Executing scheduled health check polling cycle...");
        pollAllServices();
    }

    public void pollAllServices() {
        List<MonitoringProperties.MonitoredTarget> targets = monitoringProperties.getServices();
        if (targets == null || targets.isEmpty()) {
            // Fallback default targets if none configured
            targets = List.of(
                    createDefaultTarget("user-service", "http://localhost:8081/health"),
                    createDefaultTarget("task-service", "http://localhost:8082/health")
            );
        }

        for (MonitoringProperties.MonitoredTarget target : targets) {
            checkAndRecordService(target.getName(), target.getUrl());
        }
    }

    public HealthCheck checkAndRecordService(String serviceName, String healthUrl) {
        long startTime = System.currentTimeMillis();
        String status = "DOWN";
        long responseTimeMs;

        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(healthUrl, Map.class);
            long endTime = System.currentTimeMillis();
            responseTimeMs = Math.max(1, endTime - startTime);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Object reportedStatus = response.getBody().get("status");
                if ("UP".equalsIgnoreCase(String.valueOf(reportedStatus))) {
                    status = "UP";
                }
            }
        } catch (Exception ex) {
            long endTime = System.currentTimeMillis();
            responseTimeMs = Math.max(1, endTime - startTime);
            log.warn("Health check failed for [{}] at {}: {}", serviceName, healthUrl, ex.getMessage());
            status = "DOWN";
        }

        HealthCheck check = HealthCheck.builder()
                .serviceName(serviceName)
                .timestamp(Instant.now())
                .responseTimeMs(responseTimeMs)
                .status(status)
                .build();

        HealthCheck saved = healthCheckRepository.save(check);
        log.info("Health poll recorded for [{}]: Status={}, Latency={}ms", serviceName, status, responseTimeMs);
        return saved;
    }

    private MonitoringProperties.MonitoredTarget createDefaultTarget(String name, String url) {
        MonitoringProperties.MonitoredTarget target = new MonitoringProperties.MonitoredTarget();
        target.setName(name);
        target.setUrl(url);
        return target;
    }
}
