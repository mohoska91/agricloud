package com.agricloud.api.controller;

import com.agricloud.api.dto.SensorMetricRequest;
import com.agricloud.api.entity.SensorMetric;
import com.agricloud.api.repository.SensorMetricRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SensorMetricControllerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test")
            .waitingFor(Wait.forLogMessage(".*database system is ready to accept connections.*\\n", 2));

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:3.8.0"))
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(Duration.ofSeconds(120));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SensorMetricRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void testSubmitMetric() throws Exception {
        SensorMetricRequest request = new SensorMetricRequest(
                "sensor-001",
                "temperature",
                25.5,
                Instant.now()
        );

        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(content().string(containsString("queued")));
    }

    @Test
    void testSubmitMetricWithInvalidData() throws Exception {
        SensorMetricRequest request = new SensorMetricRequest(
                "",  // Invalid: empty sensor ID
                "temperature",
                25.5,
                Instant.now()
        );

        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testQueryMetricsWithAverage() throws Exception {
        // Insert test data
        Instant now = Instant.now();
        repository.saveAll(List.of(
                new SensorMetric(null, "sensor-001", "temperature", 20.0, now.minus(2, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "temperature", 25.0, now.minus(1, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "temperature", 30.0, now)
        ));

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE")
                        .param("startDate", now.minus(1, ChronoUnit.DAYS).toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sensorId").value("sensor-001"))
                .andExpect(jsonPath("$[0].metrics.temperature").value(25.0));
    }

    @Test
    void testQueryMetricsWithInvalidDateRangeLess() throws Exception {
        Instant now = Instant.now();

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE")
                        .param("startDate", now.minus(3, ChronoUnit.HOURS).toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testQueryMetricsWithInvalidDateRangeMore() throws Exception {
        Instant now = Instant.now();
        
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE")
                        .param("startDate", now.minus(40, ChronoUnit.DAYS).toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testQueryMetricsMultipleSensors() throws Exception {
        Instant now = Instant.now();
        repository.saveAll(List.of(
                new SensorMetric(null, "sensor-001", "temperature", 20.0, now),
                new SensorMetric(null, "sensor-002", "temperature", 30.0, now),
                new SensorMetric(null, "sensor-001", "humidity", 60.0, now),
                new SensorMetric(null, "sensor-002", "humidity", 70.0, now)
        ));

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("sensorIds", "sensor-001,sensor-002")
                        .param("metrics", "temperature,humidity")
                        .param("statistic", "MAX"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void testQueryMetricsWithSum() throws Exception {
        Instant now = Instant.now();
        repository.saveAll(List.of(
                new SensorMetric(null, "sensor-001", "temperature", 10.0, now.minus(3, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "temperature", 15.0, now.minus(2, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "temperature", 20.0, now.minus(1, ChronoUnit.HOURS))
        ));

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "SUM")
                        .param("startDate", now.minus(1, ChronoUnit.DAYS).toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].metrics.temperature").value(45.0));
    }

    @Test
    void testQueryMetricsWithMin() throws Exception {
        Instant now = Instant.now();
        repository.saveAll(List.of(
                new SensorMetric(null, "sensor-001", "temperature", 25.0, now.minus(2, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "temperature", 15.0, now.minus(1, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "temperature", 30.0, now)
        ));

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "MIN")
                        .param("startDate", now.minus(1, ChronoUnit.DAYS).toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].metrics.temperature").value(15.0));
    }

    @Test
    void testQueryMetricsWithMax() throws Exception {
        Instant now = Instant.now();
        repository.saveAll(List.of(
                new SensorMetric(null, "sensor-001", "humidity", 50.0, now.minus(2, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "humidity", 75.0, now.minus(1, ChronoUnit.HOURS)),
                new SensorMetric(null, "sensor-001", "humidity", 60.0, now)
        ));

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "humidity")
                        .param("statistic", "MAX")
                        .param("startDate", now.minus(1, ChronoUnit.DAYS).toString())
                        .param("endDate", now.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].metrics.humidity").value(75.0));
    }

    @Test
    void testQueryMetricsWithNoSensorIds() throws Exception {
        Instant now = Instant.now();
        repository.saveAll(List.of(
                new SensorMetric(null, "sensor-001", "temperature", 20.0, now),
                new SensorMetric(null, "sensor-002", "temperature", 25.0, now),
                new SensorMetric(null, "sensor-003", "temperature", 30.0, now)
        ));

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void testQueryMetricsMultipleMetricTypes() throws Exception {
        Instant now = Instant.now();
        repository.saveAll(List.of(
                new SensorMetric(null, "sensor-001", "temperature", 22.0, now),
                new SensorMetric(null, "sensor-001", "humidity", 65.0, now),
                new SensorMetric(null, "sensor-001", "pressure", 1013.0, now)
        ));

        mockMvc.perform(get("/api/sensors/metrics")
                        .param("sensorIds", "sensor-001")
                        .param("metrics", "temperature,humidity,pressure")
                        .param("statistic", "AVERAGE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].metrics.temperature").value(22.0))
                .andExpect(jsonPath("$[0].metrics.humidity").value(65.0))
                .andExpect(jsonPath("$[0].metrics.pressure").value(1013.0));
    }

    @Test
    void testQueryMetricsEmptyResult() throws Exception {
        mockMvc.perform(get("/api/sensors/metrics")
                        .param("sensorIds", "non-existent-sensor")
                        .param("metrics", "temperature")
                        .param("statistic", "AVERAGE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void testSubmitMetricWithNullValue() throws Exception {
        String requestJson = """
                {
                    "sensorId": "sensor-001",
                    "metricType": "temperature",
                    "value": null,
                    "timestamp": "%s"
                }
                """.formatted(Instant.now().toString());

        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testSubmitMetricWithMissingTimestamp() throws Exception {
        String requestJson = """
                {
                    "sensorId": "sensor-001",
                    "metricType": "temperature",
                    "value": 25.5
                }
                """;

        mockMvc.perform(post("/api/sensors/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());
    }
}
