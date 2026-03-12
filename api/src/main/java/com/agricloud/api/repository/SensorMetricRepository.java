package com.agricloud.api.repository;

import com.agricloud.api.entity.SensorMetric;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface SensorMetricRepository extends JpaRepository<SensorMetric, Long> {

    @Query("SELECT sm.sensorId as sensorId, sm.metricType as metricType, MIN(sm.value) as value " +
           "FROM SensorMetric sm " +
           "WHERE (:sensorIds IS NULL OR sm.sensorId IN :sensorIds) " +
           "AND sm.metricType IN :metricTypes " +
           "AND sm.timestamp BETWEEN :startDate AND :endDate " +
           "GROUP BY sm.sensorId, sm.metricType")
    List<MetricAggregation> findMinMetrics(
            @Param("sensorIds") List<String> sensorIds,
            @Param("metricTypes") List<String> metricTypes,
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate
    );

    @Query("SELECT sm.sensorId as sensorId, sm.metricType as metricType, MAX(sm.value) as value " +
           "FROM SensorMetric sm " +
           "WHERE (:sensorIds IS NULL OR sm.sensorId IN :sensorIds) " +
           "AND sm.metricType IN :metricTypes " +
           "AND sm.timestamp BETWEEN :startDate AND :endDate " +
           "GROUP BY sm.sensorId, sm.metricType")
    List<MetricAggregation> findMaxMetrics(
            @Param("sensorIds") List<String> sensorIds,
            @Param("metricTypes") List<String> metricTypes,
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate
    );

    @Query("SELECT sm.sensorId as sensorId, sm.metricType as metricType, SUM(sm.value) as value " +
           "FROM SensorMetric sm " +
           "WHERE (:sensorIds IS NULL OR sm.sensorId IN :sensorIds) " +
           "AND sm.metricType IN :metricTypes " +
           "AND sm.timestamp BETWEEN :startDate AND :endDate " +
           "GROUP BY sm.sensorId, sm.metricType")
    List<MetricAggregation> findSumMetrics(
            @Param("sensorIds") List<String> sensorIds,
            @Param("metricTypes") List<String> metricTypes,
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate
    );

    @Query("SELECT sm.sensorId as sensorId, sm.metricType as metricType, AVG(sm.value) as value " +
           "FROM SensorMetric sm " +
           "WHERE (:sensorIds IS NULL OR sm.sensorId IN :sensorIds) " +
           "AND sm.metricType IN :metricTypes " +
           "AND sm.timestamp BETWEEN :startDate AND :endDate " +
           "GROUP BY sm.sensorId, sm.metricType")
    List<MetricAggregation> findAverageMetrics(
            @Param("sensorIds") List<String> sensorIds,
            @Param("metricTypes") List<String> metricTypes,
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate
    );

    interface MetricAggregation {
        String getSensorId();
        String getMetricType();
        Double getValue();
    }
}
