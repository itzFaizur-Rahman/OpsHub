package com.opshub.monitoringservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "app.monitoring")
@Getter
@Setter
public class MonitoringProperties {

    private long pollIntervalMs = 30000;
    private int connectTimeoutMs = 2000;
    private int readTimeoutMs = 2000;
    private List<MonitoredTarget> services = new ArrayList<>();

    @Getter
    @Setter
    public static class MonitoredTarget {
        private String name;
        private String url;
    }
}
