package com.agricloud.writer.repository;

import com.agricloud.writer.entity.SensorMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SensorMetricRepository extends JpaRepository<SensorMetric, Long> {
}
