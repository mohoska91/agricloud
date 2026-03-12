package com.agricloud.api.controller;

import com.agricloud.api.dto.MetricQueryResponse;
import com.agricloud.api.dto.SensorMetricRequest;
import com.agricloud.api.enums.StatisticType;
import com.agricloud.api.service.KafkaProducerService;
import com.agricloud.api.service.MetricQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/api/sensors/metrics")
@RequiredArgsConstructor
@Tag(name = "Sensor Metrics", description = "API endpoints for managing and querying sensor metrics")
public class SensorMetricController {

    private final KafkaProducerService kafkaProducerService;
    private final MetricQueryService metricQueryService;

    @PostMapping
    @Operation(
            summary = "Submit a sensor metric",
            description = "Accepts a new sensor metric and queues it for asynchronous processing via Kafka"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "202",
                    description = "Metric accepted and queued for processing",
                    content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request - validation failed",
                    content = @Content(mediaType = "application/json")
            )
    })
    public ResponseEntity<String> submitMetric(
            @Parameter(description = "Sensor metric data to be submitted", required = true)
            @Valid @RequestBody SensorMetricRequest request) {
        kafkaProducerService.sendMetric(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body("Metric received and queued for processing");
    }

    @GetMapping
    @Operation(
            summary = "Query sensor metrics",
            description = "Retrieves aggregated sensor metrics based on filters and date range. Defaults to last 24 hours if dates not provided."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Successfully retrieved metrics",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = MetricQueryResponse.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid parameters - date range must be between 1 and 31 days",
                    content = @Content(mediaType = "application/json")
            )
    })
    public ResponseEntity<List<MetricQueryResponse>> queryMetrics(
            @Parameter(description = "Optional list of sensor IDs to filter by. If not provided, all sensors are included.", example = "[\"sensor-001\", \"sensor-002\"]")
            @RequestParam(required = false) List<String> sensorIds,
            @Parameter(description = "List of metric types to query (e.g., temperature, humidity, soil_moisture)", required = true, example = "[\"temperature\", \"humidity\"]")
            @RequestParam List<String> metrics,
            @Parameter(description = "Type of statistical aggregation to apply", required = true, schema = @Schema(implementation = StatisticType.class))
            @RequestParam StatisticType statistic,
            @Parameter(description = "Start date for the query range in ISO-8601 format. Defaults to 24 hours before endDate.", example = "2024-01-01T00:00:00Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @Parameter(description = "End date for the query range in ISO-8601 format. Defaults to current time.", example = "2024-01-02T00:00:00Z")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate) {

        // Default to last 24 hours if dates not provided
        if (endDate == null) {
            endDate = Instant.now();
        }
        if (startDate == null) {
            startDate = endDate.minus(1, ChronoUnit.DAYS);
        }

        // Validate date range (1 day to 31 days)
        long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);
        if (daysBetween < 1 || daysBetween > 31) {
            throw new IllegalArgumentException("Date range must be between 1 and 31 days");
        }

        List<MetricQueryResponse> results = metricQueryService.queryMetrics(
                sensorIds, metrics, statistic, startDate, endDate);

        return ResponseEntity.ok(results);
    }
}
