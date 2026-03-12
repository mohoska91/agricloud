package com.agricloud.writer.service;

import com.agricloud.writer.dto.SensorMetricMessage;
import com.agricloud.writer.entity.SensorMetric;
import com.agricloud.writer.repository.SensorMetricRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {

    private final SensorMetricRepository repository;

    @KafkaListener(topics = "${app.kafka.topic.sensor-metrics}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeMetric(SensorMetricMessage message) {
        log.info("Received metric from Kafka: sensorId={}, metricType={}, value={}, timestamp={}",
                message.sensorId(), message.metricType(), message.value(), message.timestamp());

        try {
            SensorMetric entity = new SensorMetric();
            entity.setSensorId(message.sensorId());
            entity.setMetricType(message.metricType());
            entity.setValue(message.value());
            entity.setTimestamp(message.timestamp());

            repository.save(entity);
            log.info("Metric saved successfully: id={}", entity.getId());
        } catch (Exception e) {
            log.error("Failed to save metric to database", e);
            // In production, you might want to send to a dead-letter queue
            throw e;
        }
    }
}
