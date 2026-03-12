package com.agricloud.api.controller;

import com.agricloud.api.dto.MetricQueryResponse;
import com.agricloud.api.dto.SensorMetricRequest;
import com.agricloud.api.enums.StatisticType;
import com.agricloud.api.service.KafkaProducerService;
import com.agricloud.api.service.MetricQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SensorMetricController.class)
class SensorMetricControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private KafkaProducerService kafkaProducerService;

    @MockitoBean
    private MetricQueryService metricQueryService;

    @Test
    void testSubmitMetric_ValidRequest() throws Exception {
        // Given
        SensorMetricRequest request = new SensorMetricRequest(
                "sensor-001",
                "temperature",
                25.5,
                Instant.now()
        );

        // When & Then
        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(content().string(containsString("queued")));

        verify(kafkaProducerService, times(1)).sendMetric(any(SensorMetricRequest.class));
    }

    @Test
    void testSubmitMetric_MissingSensorId() throws Exception {
        // Given
        SensorMetricRequest request = new SensorMetricRequest(
                "",
                "temperature",
                25.5,
                Instant.now()
        );

        // When & Then
        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(kafkaProducerService, never()).sendMetric(any());
    }

    @Test
    void testSubmitMetric_MissingMetricType() throws Exception {
        // Given
        String requestJson = """
                {
                    "sensorId": "sensor-001",
                    "metricType": "",
                    "value": 25.5,
                    "timestamp": "%s"
                }
                """.formatted(Instant.now().toString());

        // When & Then
        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verify(kafkaProducerService, never()).sendMetric(any());
    }

    @Test
    void testSubmitMetric_NullValue() throws Exception {
        // Given
        String requestJson = """
                {
                    "sensorId": "sensor-001",
                    "metricType": "temperature",
                    "value": null,
                    "timestamp": "%s"
                }
                """.formatted(Instant.now().toString());

        // When & Then
        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verify(kafkaProducerService, never()).sendMetric(any());
    }

    @Test
    void testQueryMetrics_WithAllParameters() throws Exception {
        // Given
        Instant now = Instant.now();
        Instant startDate = now.minus(2, ChronoUnit.DAYS);
        List<MetricQueryResponse> mockResponses = List.of(
                new MetricQueryResponse("sensor-001", Map.of("temperature", 25.0))
        );

        when(metricQueryService.queryMetrics(
                eq(List.of("sensor-001")),
                eq(List.of("temperature")),
                eq(StatisticType.AVERAGE),
                any(Instant.class),
                any(Instant.class)
        )).thenReturn(mockResponses);

        // When & Then
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("sensorIds", "sensor-001")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE")
                        .param("startDate", startDate.toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sensorId").value("sensor-001"))
                .andExpect(jsonPath("$[0].metrics.temperature").value(25.0));

        verify(metricQueryService, times(1)).queryMetrics(any(), any(), any(), any(), any());
    }

    @Test
    void testQueryMetrics_WithDefaultDates() throws Exception {
        // Given
        List<MetricQueryResponse> mockResponses = List.of(
                new MetricQueryResponse("sensor-002", Map.of("humidity", 60.0))
        );

        when(metricQueryService.queryMetrics(any(), any(), any(), any(), any()))
                .thenReturn(mockResponses);

        // When & Then
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "humidity")
                        .param("statistic", "MAX"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        verify(metricQueryService, times(1)).queryMetrics(any(), any(), any(), any(), any());
    }

    @Test
    void testQueryMetrics_DateRangeTooShort() throws Exception {
        // Given
        Instant now = Instant.now();
        Instant startDate = now.minus(12, ChronoUnit.HOURS);

        // When & Then
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE")
                        .param("startDate", startDate.toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isBadRequest());

        verify(metricQueryService, never()).queryMetrics(any(), any(), any(), any(), any());
    }

    @Test
    void testQueryMetrics_DateRangeTooLong() throws Exception {
        // Given
        Instant now = Instant.now();
        Instant startDate = now.minus(40, ChronoUnit.DAYS);

        // When & Then
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE")
                        .param("startDate", startDate.toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isBadRequest());

        verify(metricQueryService, never()).queryMetrics(any(), any(), any(), any(), any());
    }

    @Test
    void testQueryMetrics_MultipleMetricsAndSensors() throws Exception {
        // Given
        Instant now = Instant.now();
        Instant startDate = now.minus(3, ChronoUnit.DAYS);

        List<MetricQueryResponse> mockResponses = List.of(
                new MetricQueryResponse("sensor-001", Map.of("temperature", 25.0, "humidity", 60.0)),
                new MetricQueryResponse("sensor-002", Map.of("temperature", 22.0, "humidity", 55.0))
        );

        when(metricQueryService.queryMetrics(any(), any(), any(), any(), any()))
                .thenReturn(mockResponses);

        // When & Then
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("sensorIds", "sensor-001", "sensor-002")
                        .param("metrics", "temperature", "humidity")
                        .param("statistic", "MIN")
                        .param("startDate", startDate.toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void testQueryMetrics_MissingRequiredParameter() throws Exception {
        // When & Then - Missing metrics parameter
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("statistic", "AVERAGE"))
                .andExpect(status().isBadRequest());

        verify(metricQueryService, never()).queryMetrics(any(), any(), any(), any(), any());
    }
}
