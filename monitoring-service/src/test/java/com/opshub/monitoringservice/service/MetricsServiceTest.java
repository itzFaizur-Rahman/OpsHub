package com.opshub.monitoringservice.service;

import com.opshub.monitoringservice.domain.HealthCheck;
import com.opshub.monitoringservice.dto.MetricsSummaryResponse;
import com.opshub.monitoringservice.repository.HealthCheckRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MetricsServiceTest {

    @Mock
    private HealthCheckRepository healthCheckRepository;

    @InjectMocks
    private MetricsService metricsService;

    @Test
    @DisplayName("Should correctly compute uptime percentage, avg latency, and counts")
    void getSummary_CalculatesAccurateMetrics() {
        List<HealthCheck> checks = List.of(
                HealthCheck.builder().id(1L).serviceName("user-service").status("UP").responseTimeMs(20L).timestamp(Instant.now()).build(),
                HealthCheck.builder().id(2L).serviceName("user-service").status("UP").responseTimeMs(40L).timestamp(Instant.now()).build(),
                HealthCheck.builder().id(3L).serviceName("user-service").status("DOWN").responseTimeMs(100L).timestamp(Instant.now()).build(),
                HealthCheck.builder().id(4L).serviceName("user-service").status("UP").responseTimeMs(20L).timestamp(Instant.now()).build()
        );

        when(healthCheckRepository.findByServiceNameOrderByTimestampDesc(eq("user-service"), any(Pageable.class)))
                .thenReturn(checks);

        MetricsSummaryResponse summary = metricsService.getSummary("user-service", 50);

        assertThat(summary).isNotNull();
        assertThat(summary.getServiceName()).isEqualTo("user-service");
        assertThat(summary.getTotalChecks()).isEqualTo(4);
        assertThat(summary.getUpCount()).isEqualTo(3);
        assertThat(summary.getDownCount()).isEqualTo(1);
        assertThat(summary.getUptimePercentage()).isEqualTo(75.0);
        assertThat(summary.getAvgResponseTimeMs()).isEqualTo(45.0);
        assertThat(summary.getMinResponseTimeMs()).isEqualTo(20.0);
        assertThat(summary.getMaxResponseTimeMs()).isEqualTo(100.0);
        assertThat(summary.getCurrentStatus()).isEqualTo("UP");
    }
}
