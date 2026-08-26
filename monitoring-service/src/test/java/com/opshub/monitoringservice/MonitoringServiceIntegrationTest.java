package com.opshub.monitoringservice;

import com.opshub.monitoringservice.domain.HealthCheck;
import com.opshub.monitoringservice.dto.HealthCheckDto;
import com.opshub.monitoringservice.dto.MetricsSummaryResponse;
import com.opshub.monitoringservice.repository.HealthCheckRepository;
import com.opshub.monitoringservice.service.MetricsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MonitoringServiceIntegrationTest {

    @Autowired
    private MetricsService metricsService;

    @Autowired
    private HealthCheckRepository healthCheckRepository;

    @BeforeEach
    void setUp() {
        healthCheckRepository.deleteAll();
    }

    @Test
    @DisplayName("Integration: Storing and aggregating metrics in Monitoring Service context")
    void fullMetricsIntegrationTest() {
        // Insert sample records
        healthCheckRepository.save(HealthCheck.builder().serviceName("user-service").status("UP").responseTimeMs(15L).timestamp(Instant.now()).build());
        healthCheckRepository.save(HealthCheck.builder().serviceName("user-service").status("UP").responseTimeMs(25L).timestamp(Instant.now()).build());
        healthCheckRepository.save(HealthCheck.builder().serviceName("task-service").status("UP").responseTimeMs(30L).timestamp(Instant.now()).build());

        List<HealthCheckDto> userMetrics = metricsService.getRecentMetrics("user-service", 10);
        assertThat(userMetrics).hasSize(2);

        MetricsSummaryResponse summary = metricsService.getSummary("user-service", 10);
        assertThat(summary.getUptimePercentage()).isEqualTo(100.0);
        assertThat(summary.getAvgResponseTimeMs()).isEqualTo(20.0);

        List<MetricsSummaryResponse> allSummaries = metricsService.getAllSummaries(10);
        assertThat(allSummaries).hasSize(2);
    }
}
