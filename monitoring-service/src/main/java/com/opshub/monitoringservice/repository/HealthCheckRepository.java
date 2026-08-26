package com.opshub.monitoringservice.repository;

import com.opshub.monitoringservice.domain.HealthCheck;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HealthCheckRepository extends JpaRepository<HealthCheck, Long> {

    List<HealthCheck> findByServiceNameOrderByTimestampDesc(String serviceName, Pageable pageable);

    List<HealthCheck> findTop50ByServiceNameOrderByTimestampDesc(String serviceName);

    List<HealthCheck> findTop100ByOrderByTimestampDesc();

    @Query("SELECT DISTINCT h.serviceName FROM HealthCheck h")
    List<String> findDistinctServiceNames();

    long countByServiceNameAndStatus(String serviceName, String status);

    long countByServiceName(String serviceName);
}
