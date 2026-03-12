package com.agricloud.api.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Type of statistical aggregation to apply to sensor metrics")
public enum StatisticType {
    @Schema(description = "Minimum value")
    MIN,
    @Schema(description = "Maximum value")
    MAX,
    @Schema(description = "Sum of all values")
    SUM,
    @Schema(description = "Average (mean) of all values")
    AVERAGE
}
