package com.agricloud.api.service;

import com.agricloud.api.dto.SensorMetricRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, SensorMetricRequest> kafkaTemplate;

    @Value("${app.kafka.topic.sensor-metrics}")
    private String topic;

    public void sendMetric(SensorMetricRequest request) {
        log.info("Sending metric to Kafka: sensorId={}, metricType={}",
                request.sensorId(), request.metricType());

        kafkaTemplate.send(topic, request.sensorId(), request)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send metric to Kafka", ex);
                    } else {
                        log.info("Metric sent successfully to partition {}",
                                result.getRecordMetadata().partition());
                    }
                });
    }
}
