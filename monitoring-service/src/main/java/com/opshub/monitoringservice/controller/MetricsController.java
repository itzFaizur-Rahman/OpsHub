package com.opshub.monitoringservice.controller;

import com.opshub.monitoringservice.dto.HealthCheckDto;
import com.opshub.monitoringservice.dto.MetricsSummaryResponse;
import com.opshub.monitoringservice.service.MetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/metrics")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MetricsController {

    private final MetricsService metricsService;

    @GetMapping("/{serviceName}")
    public ResponseEntity<List<HealthCheckDto>> getMetrics(
            @PathVariable("serviceName") String serviceName,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        List<HealthCheckDto> metrics = metricsService.getRecentMetrics(serviceName, limit);
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/{serviceName}/summary")
    public ResponseEntity<MetricsSummaryResponse> getSummary(
            @PathVariable("serviceName") String serviceName,
            @RequestParam(value = "sampleSize", defaultValue = "50") int sampleSize) {
        MetricsSummaryResponse summary = metricsService.getSummary(serviceName, sampleSize);
        return ResponseEntity.ok(summary);
    }

    @GetMapping
    public ResponseEntity<List<HealthCheckDto>> getAllMetrics(
            @RequestParam(value = "limit", defaultValue = "100") int limit) {
        List<HealthCheckDto> metrics = metricsService.getAllRecentMetrics(limit);
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/summary")
    public ResponseEntity<List<MetricsSummaryResponse>> getAllSummaries(
            @RequestParam(value = "sampleSize", defaultValue = "50") int sampleSize) {
        List<MetricsSummaryResponse> summaries = metricsService.getAllSummaries(sampleSize);
        return ResponseEntity.ok(summaries);
    }
}
