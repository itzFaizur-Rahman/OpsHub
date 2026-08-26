package com.opshub.monitoringservice.dto;

import com.opshub.monitoringservice.domain.HealthCheck;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HealthCheckDto {
    private Long id;
    private String serviceName;
    private Instant timestamp;
    private Long responseTimeMs;
    private String status;

    public static HealthCheckDto fromEntity(HealthCheck entity) {
        return HealthCheckDto.builder()
                .id(entity.getId())
                .serviceName(entity.getServiceName())
                .timestamp(entity.getTimestamp())
                .responseTimeMs(entity.getResponseTimeMs())
                .status(entity.getStatus())
                .build();
    }
}
