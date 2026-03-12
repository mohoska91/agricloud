package com.agricloud.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "Response object containing aggregated sensor metrics")
public record MetricQueryResponse(
    @Schema(description = "Unique identifier of the sensor", example = "sensor-001")
    String sensorId,

    @Schema(description = "Map of metric types to their aggregated values", example = "{\"temperature\": 23.5, \"humidity\": 65.2}")
    Map<String, Double> metrics // metric type -> aggregated value
) {}
