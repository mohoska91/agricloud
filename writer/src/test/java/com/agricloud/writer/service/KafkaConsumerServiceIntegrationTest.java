package com.agricloud.writer.service;

import com.agricloud.writer.dto.SensorMetricMessage;
import com.agricloud.writer.entity.SensorMetric;
import com.agricloud.writer.repository.SensorMetricRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
class KafkaConsumerServiceIntegrationTest {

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
    private SensorMetricRepository repository;

    @Autowired
    private KafkaTemplate<String, SensorMetricMessage> kafkaTemplate;

    private static final String TOPIC = "sensor-metrics";

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void testConsumeMetric_EndToEnd() {
        // Given
        Instant timestamp = Instant.now();
        SensorMetricMessage message = new SensorMetricMessage(
                "sensor-001",
                "temperature",
                25.5,
                timestamp
        );

        // When
        kafkaTemplate.send(TOPIC, message.sensorId(), message);

        // Then
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<SensorMetric> metrics = repository.findAll();
                    assertThat(metrics).hasSize(1);
                    assertThat(metrics.get(0).getSensorId()).isEqualTo("sensor-001");
                    assertThat(metrics.get(0).getMetricType()).isEqualTo("temperature");
                    assertThat(metrics.get(0).getValue()).isEqualTo(25.5);
                    assertThat(metrics.get(0).getTimestamp()).isEqualTo(timestamp);
                });
    }

    @Test
    void testConsumeMultipleMetrics() {
        // Given
        Instant timestamp1 = Instant.now();
        Instant timestamp2 = timestamp1.plusSeconds(60);

        SensorMetricMessage message1 = new SensorMetricMessage(
                "sensor-001",
                "temperature",
                20.0,
                timestamp1
        );

        SensorMetricMessage message2 = new SensorMetricMessage(
                "sensor-002",
                "humidity",
                65.0,
                timestamp2
        );

        // When
        kafkaTemplate.send(TOPIC, message1.sensorId(), message1);
        kafkaTemplate.send(TOPIC, message2.sensorId(), message2);

        // Then
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<SensorMetric> metrics = repository.findAll();
                    assertThat(metrics).hasSize(2);

                    assertThat(metrics)
                            .extracting(SensorMetric::getSensorId)
                            .containsExactlyInAnyOrder("sensor-001", "sensor-002");

                    assertThat(metrics)
                            .extracting(SensorMetric::getMetricType)
                            .containsExactlyInAnyOrder("temperature", "humidity");
                });
    }

    @Test
    void testConsumeSameSensorMultipleTimes() {
        // Given
        Instant timestamp = Instant.now();
        SensorMetricMessage message1 = new SensorMetricMessage("sensor-001", "temperature", 20.0, timestamp);
        SensorMetricMessage message2 = new SensorMetricMessage("sensor-001", "temperature", 25.0, timestamp.plusSeconds(60));
        SensorMetricMessage message3 = new SensorMetricMessage("sensor-001", "temperature", 30.0, timestamp.plusSeconds(120));

        // When
        kafkaTemplate.send(TOPIC, message1.sensorId(), message1);
        kafkaTemplate.send(TOPIC, message2.sensorId(), message2);
        kafkaTemplate.send(TOPIC, message3.sensorId(), message3);

        // Then
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<SensorMetric> metrics = repository.findAll();
                    assertThat(metrics).hasSize(3);
                    assertThat(metrics)
                            .extracting(SensorMetric::getValue)
                            .containsExactlyInAnyOrder(20.0, 25.0, 30.0);
                });
    }

    @Test
    void testConsumeDifferentMetricTypes() {
        // Given
        Instant timestamp = Instant.now();
        SensorMetricMessage tempMessage = new SensorMetricMessage("sensor-001", "temperature", 22.0, timestamp);
        SensorMetricMessage humidityMessage = new SensorMetricMessage("sensor-001", "humidity", 60.0, timestamp);
        SensorMetricMessage pressureMessage = new SensorMetricMessage("sensor-001", "pressure", 1013.0, timestamp);

        // When
        kafkaTemplate.send(TOPIC, tempMessage.sensorId(), tempMessage);
        kafkaTemplate.send(TOPIC, humidityMessage.sensorId(), humidityMessage);
        kafkaTemplate.send(TOPIC, pressureMessage.sensorId(), pressureMessage);

        // Then
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<SensorMetric> metrics = repository.findAll();
                    assertThat(metrics).hasSize(3);
                    assertThat(metrics)
                            .extracting(SensorMetric::getMetricType)
                            .containsExactlyInAnyOrder("temperature", "humidity", "pressure");
                });
    }

    @Test
    void testPersistenceAfterConsumption() {
        // Given
        Instant timestamp = Instant.now();
        SensorMetricMessage message = new SensorMetricMessage(
                "sensor-999",
                "custom-metric",
                99.99,
                timestamp
        );

        // When
        kafkaTemplate.send(TOPIC, message.sensorId(), message);

        // Then
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                    List<SensorMetric> metrics = repository.findAll();
                    assertThat(metrics).hasSize(1);

                    SensorMetric savedMetric = metrics.get(0);
                    assertThat(savedMetric.getId()).isNotNull();
                    assertThat(savedMetric.getSensorId()).isEqualTo("sensor-999");
                    assertThat(savedMetric.getMetricType()).isEqualTo("custom-metric");
                    assertThat(savedMetric.getValue()).isEqualTo(99.99);
                    assertThat(savedMetric.getTimestamp()).isEqualTo(timestamp);
                });
    }
}
