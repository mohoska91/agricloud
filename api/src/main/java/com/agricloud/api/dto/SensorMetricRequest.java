package com.agricloud.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

@Schema(description = "Request object for submitting a sensor metric")
public record SensorMetricRequest(
    @Schema(description = "Unique identifier of the sensor", example = "sensor-001", required = true)
    @NotBlank(message = "Sensor ID is required")
    String sensorId,

    @Schema(description = "Type of metric being recorded", example = "temperature", required = true)
    @NotBlank(message = "Metric type is required")
    String metricType,

    @Schema(description = "Numeric value of the metric", example = "23.5", required = true)
    @NotNull(message = "Value is required")
    Double value,

    @Schema(description = "Timestamp when the metric was recorded in ISO-8601 format", example = "2024-01-15T10:30:00Z", required = true)
    @NotNull(message = "Timestamp is required")
    Instant timestamp
) {}
