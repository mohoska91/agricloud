package com.agricloud.api.service;

import com.agricloud.api.dto.MetricQueryResponse;
import com.agricloud.api.enums.StatisticType;
import com.agricloud.api.repository.SensorMetricRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MetricQueryService {

    private final SensorMetricRepository repository;

    public List<MetricQueryResponse> queryMetrics(
            List<String> sensorIds,
            List<String> metricTypes,
            StatisticType statistic,
            Instant startDate,
            Instant endDate) {

        log.info("Querying metrics: sensorIds={}, metricTypes={}, statistic={}, dateRange=[{}, {}]",
                sensorIds, metricTypes, statistic, startDate, endDate);

        List<SensorMetricRepository.MetricAggregation> aggregations = switch (statistic) {
            case MIN -> repository.findMinMetrics(sensorIds, metricTypes, startDate, endDate);
            case MAX -> repository.findMaxMetrics(sensorIds, metricTypes, startDate, endDate);
            case SUM -> repository.findSumMetrics(sensorIds, metricTypes, startDate, endDate);
            case AVERAGE -> repository.findAverageMetrics(sensorIds, metricTypes, startDate, endDate);
        };

        // Group by sensor ID and collect metrics
        Map<String, Map<String, Double>> groupedResults = aggregations.stream()
                .collect(Collectors.groupingBy(
                        SensorMetricRepository.MetricAggregation::getSensorId,
                        Collectors.toMap(
                                SensorMetricRepository.MetricAggregation::getMetricType,
                                SensorMetricRepository.MetricAggregation::getValue
                        )
                ));

        return groupedResults.entrySet().stream()
                .map(entry -> new MetricQueryResponse(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }
}
