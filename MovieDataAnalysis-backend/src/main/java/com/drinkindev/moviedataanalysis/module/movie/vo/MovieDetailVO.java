package com.drinkindev.moviedataanalysis.module.movie.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MovieDetailVO {

    private Long movieId;

    private String title;

    private String originalTitle;

    private String summary;

    private String posterUrl;

    private LocalDate releaseDate;

    private Integer runtimeMinutes;

    private String language;

    private String region;

    private BigDecimal avgScore;

    private Integer scoreCount;

    @Builder.Default
    private List<String> genreNames = Collections.emptyList();

    @Builder.Default
    private List<String> tagNames = Collections.emptyList();

    @Builder.Default
    private List<MovieCreditVO> credits = Collections.emptyList();

    private Boolean userFavorite;

    private Boolean userRated;
}
