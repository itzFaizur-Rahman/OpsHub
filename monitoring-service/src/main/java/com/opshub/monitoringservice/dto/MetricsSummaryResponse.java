package com.opshub.monitoringservice.dto;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetricsSummaryResponse {
    private String serviceName;
    private double avgResponseTimeMs;
    private double minResponseTimeMs;
    private double maxResponseTimeMs;
    private double uptimePercentage;
    private long totalChecks;
    private long upCount;
    private long downCount;
    private String currentStatus;
    private Instant lastCheckedAt;
}
