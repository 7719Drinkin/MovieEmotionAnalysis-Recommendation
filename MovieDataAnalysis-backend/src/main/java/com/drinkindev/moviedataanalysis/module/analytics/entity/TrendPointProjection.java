package com.drinkindev.moviedataanalysis.module.analytics.entity;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class TrendPointProjection {

    private String axisLabel;

    private BigDecimal metricValue;

    private Long genreId;

    private String genreName;
}
