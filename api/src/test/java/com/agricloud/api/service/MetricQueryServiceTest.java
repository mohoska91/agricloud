package com.agricloud.api.service;

import com.agricloud.api.dto.MetricQueryResponse;
import com.agricloud.api.enums.StatisticType;
import com.agricloud.api.repository.SensorMetricRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MetricQueryServiceTest {

    @Mock
    private SensorMetricRepository repository;

    @InjectMocks
    private MetricQueryService metricQueryService;

    @Test
    void testQueryMetrics_WithMinStatistic() {
        // Given
        List<String> sensorIds = List.of("sensor-001");
        List<String> metricTypes = List.of("temperature");
        Instant startDate = Instant.now().minusSeconds(3600);
        Instant endDate = Instant.now();

        SensorMetricRepository.MetricAggregation aggregation = createMetricAggregation("sensor-001", "temperature", 15.0);
        when(repository.findMinMetrics(eq(sensorIds), eq(metricTypes), eq(startDate), eq(endDate)))
                .thenReturn(List.of(aggregation));

        // When
        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metricTypes, StatisticType.MIN, startDate, endDate);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).sensorId()).isEqualTo("sensor-001");
        assertThat(results.get(0).metrics()).containsEntry("temperature", 15.0);
        verify(repository).findMinMetrics(sensorIds, metricTypes, startDate, endDate);
        verify(repository, never()).findMaxMetrics(any(), any(), any(), any());
    }

    @Test
    void testQueryMetrics_WithMaxStatistic() {
        // Given
        List<String> sensorIds = List.of("sensor-002");
        List<String> metricTypes = List.of("humidity");
        Instant startDate = Instant.now().minusSeconds(7200);
        Instant endDate = Instant.now();

        SensorMetricRepository.MetricAggregation aggregation = createMetricAggregation("sensor-002", "humidity", 95.0);
        when(repository.findMaxMetrics(eq(sensorIds), eq(metricTypes), eq(startDate), eq(endDate)))
                .thenReturn(List.of(aggregation));

        // When
        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metricTypes, StatisticType.MAX, startDate, endDate);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).sensorId()).isEqualTo("sensor-002");
        assertThat(results.get(0).metrics()).containsEntry("humidity", 95.0);
        verify(repository).findMaxMetrics(sensorIds, metricTypes, startDate, endDate);
    }

    @Test
    void testQueryMetrics_WithSumStatistic() {
        // Given
        List<String> sensorIds = null;
        List<String> metricTypes = List.of("pressure");
        Instant startDate = Instant.now().minusSeconds(1800);
        Instant endDate = Instant.now();

        SensorMetricRepository.MetricAggregation aggregation = createMetricAggregation("sensor-003", "pressure", 500.0);
        when(repository.findSumMetrics(eq(sensorIds), eq(metricTypes), eq(startDate), eq(endDate)))
                .thenReturn(List.of(aggregation));

        // When
        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metricTypes, StatisticType.SUM, startDate, endDate);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).sensorId()).isEqualTo("sensor-003");
        assertThat(results.get(0).metrics()).containsEntry("pressure", 500.0);
        verify(repository).findSumMetrics(sensorIds, metricTypes, startDate, endDate);
    }

    @Test
    void testQueryMetrics_WithAverageStatistic() {
        // Given
        List<String> sensorIds = List.of("sensor-004");
        List<String> metricTypes = List.of("temperature");
        Instant startDate = Instant.now().minusSeconds(3600);
        Instant endDate = Instant.now();

        SensorMetricRepository.MetricAggregation aggregation = createMetricAggregation("sensor-004", "temperature", 22.5);
        when(repository.findAverageMetrics(eq(sensorIds), eq(metricTypes), eq(startDate), eq(endDate)))
                .thenReturn(List.of(aggregation));

        // When
        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metricTypes, StatisticType.AVERAGE, startDate, endDate);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).sensorId()).isEqualTo("sensor-004");
        assertThat(results.get(0).metrics()).containsEntry("temperature", 22.5);
        verify(repository).findAverageMetrics(sensorIds, metricTypes, startDate, endDate);
    }

    @Test
    void testQueryMetrics_WithMultipleMetricTypes() {
        // Given
        List<String> sensorIds = List.of("sensor-005");
        List<String> metricTypes = List.of("temperature", "humidity");
        Instant startDate = Instant.now().minusSeconds(3600);
        Instant endDate = Instant.now();

        List<SensorMetricRepository.MetricAggregation> aggregations = List.of(
                createMetricAggregation("sensor-005", "temperature", 25.0),
                createMetricAggregation("sensor-005", "humidity", 60.0)
        );

        when(repository.findAverageMetrics(eq(sensorIds), eq(metricTypes), eq(startDate), eq(endDate)))
                .thenReturn(aggregations);

        // When
        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metricTypes, StatisticType.AVERAGE, startDate, endDate);

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).sensorId()).isEqualTo("sensor-005");
        assertThat(results.get(0).metrics())
                .hasSize(2)
                .containsEntry("temperature", 25.0)
                .containsEntry("humidity", 60.0);
    }

    @Test
    void testQueryMetrics_WithMultipleSensors() {
        // Given
        List<String> sensorIds = List.of("sensor-001", "sensor-002");
        List<String> metricTypes = List.of("temperature");
        Instant startDate = Instant.now().minusSeconds(3600);
        Instant endDate = Instant.now();

        List<SensorMetricRepository.MetricAggregation> aggregations = List.of(
                createMetricAggregation("sensor-001", "temperature", 20.0),
                createMetricAggregation("sensor-002", "temperature", 30.0)
        );

        when(repository.findMaxMetrics(eq(sensorIds), eq(metricTypes), eq(startDate), eq(endDate)))
                .thenReturn(aggregations);

        // When
        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metricTypes, StatisticType.MAX, startDate, endDate);

        // Then
        assertThat(results).hasSize(2);
        assertThat(results).extracting(MetricQueryResponse::sensorId)
                .containsExactlyInAnyOrder("sensor-001", "sensor-002");
    }

    @Test
    void testQueryMetrics_WithEmptyResults() {
        // Given
        List<String> sensorIds = List.of("sensor-999");
        List<String> metricTypes = List.of("temperature");
        Instant startDate = Instant.now().minusSeconds(3600);
        Instant endDate = Instant.now();

        when(repository.findAverageMetrics(eq(sensorIds), eq(metricTypes), eq(startDate), eq(endDate)))
                .thenReturn(List.of());

        // When
        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metricTypes, StatisticType.AVERAGE, startDate, endDate);

        // Then
        assertThat(results).isEmpty();
    }

    private SensorMetricRepository.MetricAggregation createMetricAggregation(
            String sensorId, String metricType, Double value) {
        return new SensorMetricRepository.MetricAggregation() {
            @Override
            public String getSensorId() {
                return sensorId;
            }

            @Override
            public String getMetricType() {
                return metricType;
            }

            @Override
            public Double getValue() {
                return value;
            }
        };
    }
}
