package com.agricloud.writer.service;

import com.agricloud.writer.dto.SensorMetricMessage;
import com.agricloud.writer.entity.SensorMetric;
import com.agricloud.writer.repository.SensorMetricRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaConsumerServiceTest {

    @Mock
    private SensorMetricRepository repository;

    @InjectMocks
    private KafkaConsumerService kafkaConsumerService;

    @Captor
    private ArgumentCaptor<SensorMetric> metricCaptor;

    @Test
    void testConsumeMetric_Success() {
        // Given
        Instant timestamp = Instant.now();
        SensorMetricMessage message = new SensorMetricMessage(
                "sensor-001",
                "temperature",
                25.5,
                timestamp
        );

        SensorMetric savedEntity = new SensorMetric();
        savedEntity.setId(1L);
        savedEntity.setSensorId("sensor-001");
        savedEntity.setMetricType("temperature");
        savedEntity.setValue(25.5);
        savedEntity.setTimestamp(timestamp);

        when(repository.save(any(SensorMetric.class))).thenReturn(savedEntity);

        // When
        kafkaConsumerService.consumeMetric(message);

        // Then
        verify(repository).save(metricCaptor.capture());
        SensorMetric capturedMetric = metricCaptor.getValue();

        assertThat(capturedMetric.getSensorId()).isEqualTo("sensor-001");
        assertThat(capturedMetric.getMetricType()).isEqualTo("temperature");
        assertThat(capturedMetric.getValue()).isEqualTo(25.5);
        assertThat(capturedMetric.getTimestamp()).isEqualTo(timestamp);
    }

    @Test
    void testConsumeMetric_WithDifferentMetricType() {
        // Given
        Instant timestamp = Instant.now();
        SensorMetricMessage message = new SensorMetricMessage(
                "sensor-002",
                "humidity",
                60.0,
                timestamp
        );

        when(repository.save(any(SensorMetric.class))).thenReturn(new SensorMetric());

        // When
        kafkaConsumerService.consumeMetric(message);

        // Then
        verify(repository).save(metricCaptor.capture());
        SensorMetric capturedMetric = metricCaptor.getValue();

        assertThat(capturedMetric.getSensorId()).isEqualTo("sensor-002");
        assertThat(capturedMetric.getMetricType()).isEqualTo("humidity");
        assertThat(capturedMetric.getValue()).isEqualTo(60.0);
    }

    @Test
    void testConsumeMetric_DatabaseError() {
        // Given
        SensorMetricMessage message = new SensorMetricMessage(
                "sensor-003",
                "pressure",
                101.3,
                Instant.now()
        );

        when(repository.save(any(SensorMetric.class)))
                .thenThrow(new RuntimeException("Database connection failed"));

        // When & Then
        assertThatThrownBy(() -> kafkaConsumerService.consumeMetric(message))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Database connection failed");

        verify(repository).save(any(SensorMetric.class));
    }

    @Test
    void testConsumeMetric_EnsureRepositoryCalled() {
        // Given
        SensorMetricMessage message = new SensorMetricMessage(
                "sensor-004",
                "temperature",
                20.0,
                Instant.now()
        );

        when(repository.save(any(SensorMetric.class))).thenReturn(new SensorMetric());

        // When
        kafkaConsumerService.consumeMetric(message);

        // Then
        verify(repository, times(1)).save(any(SensorMetric.class));
    }

    @Test
    void testConsumeMetric_VerifyEntityMapping() {
        // Given
        Instant specificTimestamp = Instant.parse("2024-01-15T10:30:00Z");
        SensorMetricMessage message = new SensorMetricMessage(
                "sensor-999",
                "custom-metric",
                99.99,
                specificTimestamp
        );

        when(repository.save(any(SensorMetric.class))).thenReturn(new SensorMetric());

        // When
        kafkaConsumerService.consumeMetric(message);

        // Then
        verify(repository).save(metricCaptor.capture());
        SensorMetric capturedMetric = metricCaptor.getValue();

        assertThat(capturedMetric.getId()).isNull(); // ID should be null before save
        assertThat(capturedMetric.getSensorId()).isEqualTo("sensor-999");
        assertThat(capturedMetric.getMetricType()).isEqualTo("custom-metric");
        assertThat(capturedMetric.getValue()).isEqualTo(99.99);
        assertThat(capturedMetric.getTimestamp()).isEqualTo(specificTimestamp);
    }
}
