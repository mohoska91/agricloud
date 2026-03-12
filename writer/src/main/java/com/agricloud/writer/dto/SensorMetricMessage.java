package com.agricloud.writer.dto;

import java.time.Instant;

public record SensorMetricMessage(
    String sensorId,
    String metricType,
    Double value,
    Instant timestamp
) {}
