package com.opshub.monitoringservice.service;

import com.opshub.monitoringservice.domain.HealthCheck;
import com.opshub.monitoringservice.dto.HealthCheckDto;
import com.opshub.monitoringservice.dto.MetricsSummaryResponse;
import com.opshub.monitoringservice.repository.HealthCheckRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MetricsService {

    private final HealthCheckRepository healthCheckRepository;

    @Transactional(readOnly = true)
    public List<HealthCheckDto> getRecentMetrics(String serviceName, int limit) {
        int effectiveLimit = Math.min(Math.max(limit, 1), 500);
        List<HealthCheck> records = healthCheckRepository.findByServiceNameOrderByTimestampDesc(
                serviceName, PageRequest.of(0, effectiveLimit));

        return records.stream()
                .map(HealthCheckDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<HealthCheckDto> getAllRecentMetrics(int limit) {
        int effectiveLimit = Math.min(Math.max(limit, 1), 500);
        return healthCheckRepository.findTop100ByOrderByTimestampDesc().stream()
                .limit(effectiveLimit)
                .map(HealthCheckDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MetricsSummaryResponse getSummary(String serviceName, int sampleSize) {
        int limit = Math.min(Math.max(sampleSize, 1), 500);
        List<HealthCheck> records = healthCheckRepository.findByServiceNameOrderByTimestampDesc(
                serviceName, PageRequest.of(0, limit));

        if (records.isEmpty()) {
            return MetricsSummaryResponse.builder()
                    .serviceName(serviceName)
                    .avgResponseTimeMs(0.0)
                    .minResponseTimeMs(0.0)
                    .maxResponseTimeMs(0.0)
                    .uptimePercentage(0.0)
                    .totalChecks(0)
                    .upCount(0)
                    .downCount(0)
                    .currentStatus("UNKNOWN")
                    .lastCheckedAt(null)
                    .build();
        }

        long upCount = records.stream().filter(r -> "UP".equalsIgnoreCase(r.getStatus())).count();
        long downCount = records.size() - upCount;
        double uptimePercentage = ((double) upCount / records.size()) * 100.0;

        OptionalDouble avg = records.stream()
                .mapToLong(HealthCheck::getResponseTimeMs)
                .average();

        long min = records.stream()
                .mapToLong(HealthCheck::getResponseTimeMs)
                .min()
                .orElse(0L);

        long max = records.stream()
                .mapToLong(HealthCheck::getResponseTimeMs)
                .max()
                .orElse(0L);

        HealthCheck latest = records.get(0);

        return MetricsSummaryResponse.builder()
                .serviceName(serviceName)
                .avgResponseTimeMs(Math.round(avg.orElse(0.0) * 100.0) / 100.0)
                .minResponseTimeMs(min)
                .maxResponseTimeMs(max)
                .uptimePercentage(Math.round(uptimePercentage * 100.0) / 100.0)
                .totalChecks(records.size())
                .upCount(upCount)
                .downCount(downCount)
                .currentStatus(latest.getStatus())
                .lastCheckedAt(latest.getTimestamp())
                .build();
    }

    @Transactional(readOnly = true)
    public List<MetricsSummaryResponse> getAllSummaries(int sampleSize) {
        List<String> services = healthCheckRepository.findDistinctServiceNames();
        if (services.isEmpty()) {
            services = List.of("user-service", "task-service");
        }

        return services.stream()
                .map(s -> getSummary(s, sampleSize))
                .collect(Collectors.toList());
    }
}
