package com.agricloud.api.service;

import com.agricloud.api.dto.SensorMetricRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaProducerServiceTest {

    @Mock
    private KafkaTemplate<String, SensorMetricRequest> kafkaTemplate;

    @InjectMocks
    private KafkaProducerService kafkaProducerService;

    @Captor
    private ArgumentCaptor<String> topicCaptor;

    @Captor
    private ArgumentCaptor<String> keyCaptor;

    @Captor
    private ArgumentCaptor<SensorMetricRequest> requestCaptor;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(kafkaProducerService, "topic", "sensor-metrics");
    }

    @Test
    void testSendMetric_Success() {
        // Given
        SensorMetricRequest request = new SensorMetricRequest(
                "sensor-001",
                "temperature",
                25.5,
                Instant.now()
        );

        CompletableFuture<SendResult<String, SensorMetricRequest>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));

        when(kafkaTemplate.send(any(String.class), any(String.class), any(SensorMetricRequest.class)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendMetric(request);

        // Then
        verify(kafkaTemplate).send(topicCaptor.capture(), keyCaptor.capture(), requestCaptor.capture());
        assertThat(topicCaptor.getValue()).isEqualTo("sensor-metrics");
        assertThat(keyCaptor.getValue()).isEqualTo("sensor-001");
        assertThat(requestCaptor.getValue()).isEqualTo(request);
    }

    @Test
    void testSendMetric_WithCorrectSensorIdAsKey() {
        // Given
        SensorMetricRequest request = new SensorMetricRequest(
                "sensor-123",
                "humidity",
                60.0,
                Instant.now()
        );

        CompletableFuture<SendResult<String, SensorMetricRequest>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));

        when(kafkaTemplate.send(any(String.class), any(String.class), any(SensorMetricRequest.class)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendMetric(request);

        // Then
        verify(kafkaTemplate).send(eq("sensor-metrics"), eq("sensor-123"), eq(request));
    }

    @Test
    void testSendMetric_VerifyMethodCalled() {
        // Given
        SensorMetricRequest request = new SensorMetricRequest(
                "sensor-999",
                "pressure",
                101.3,
                Instant.now()
        );

        CompletableFuture<SendResult<String, SensorMetricRequest>> future =
                CompletableFuture.completedFuture(mock(SendResult.class));

        when(kafkaTemplate.send(any(String.class), any(String.class), any(SensorMetricRequest.class)))
                .thenReturn(future);

        // When
        kafkaProducerService.sendMetric(request);

        // Then
        verify(kafkaTemplate, times(1)).send(any(String.class), any(String.class), any(SensorMetricRequest.class));
    }
}
