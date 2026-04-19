package com.drinkindev.moviedataanalysis.module.analytics.vo;

import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class TrendPointVO {

    private String axisLabel;

    private BigDecimal metricValue;

    private Long genreId;

    private String genreName;
}
