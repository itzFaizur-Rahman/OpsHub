package com.opshub.monitoringservice.service;

import com.opshub.monitoringservice.config.MonitoringProperties;
import com.opshub.monitoringservice.domain.HealthCheck;
import com.opshub.monitoringservice.repository.HealthCheckRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HealthPollerServiceTest {

    @Mock
    private HealthCheckRepository healthCheckRepository;

    @Mock
    private RestTemplate restTemplate;

    private MonitoringProperties monitoringProperties;
    private HealthPollerService healthPollerService;

    @BeforeEach
    void setUp() {
        monitoringProperties = new MonitoringProperties();
        healthPollerService = new HealthPollerService(healthCheckRepository, restTemplate, monitoringProperties);
    }

    @Test
    @DisplayName("Should record UP status when health endpoint responds with 200 and status UP")
    void checkAndRecordService_Healthy() {
        Map<String, Object> responseBody = Map.of("status", "UP", "service", "user-service");
        ResponseEntity<Map> responseEntity = new ResponseEntity<>(responseBody, HttpStatus.OK);

        when(restTemplate.getForEntity(eq("http://localhost:8081/health"), eq(Map.class)))
                .thenReturn(responseEntity);

        when(healthCheckRepository.save(any(HealthCheck.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HealthCheck result = healthPollerService.checkAndRecordService("user-service", "http://localhost:8081/health");

        assertThat(result).isNotNull();
        assertThat(result.getServiceName()).isEqualTo("user-service");
        assertThat(result.getStatus()).isEqualTo("UP");
        assertThat(result.getResponseTimeMs()).isGreaterThanOrEqualTo(1);

        ArgumentCaptor<HealthCheck> captor = ArgumentCaptor.forClass(HealthCheck.class);
        verify(healthCheckRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("UP");
    }

    @Test
    @DisplayName("Should record DOWN status when target service times out or connection fails")
    void checkAndRecordService_Unhealthy_TimesOut() {
        when(restTemplate.getForEntity(eq("http://localhost:8082/health"), eq(Map.class)))
                .thenThrow(new ResourceAccessException("Connection timed out"));

        when(healthCheckRepository.save(any(HealthCheck.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HealthCheck result = healthPollerService.checkAndRecordService("task-service", "http://localhost:8082/health");

        assertThat(result).isNotNull();
        assertThat(result.getServiceName()).isEqualTo("task-service");
        assertThat(result.getStatus()).isEqualTo("DOWN");
        assertThat(result.getResponseTimeMs()).isGreaterThanOrEqualTo(1);

        ArgumentCaptor<HealthCheck> captor = ArgumentCaptor.forClass(HealthCheck.class);
        verify(healthCheckRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("DOWN");
    }
}
