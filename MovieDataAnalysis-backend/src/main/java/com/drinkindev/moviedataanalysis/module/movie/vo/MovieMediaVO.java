package com.drinkindev.moviedataanalysis.module.movie.vo;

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
public class MovieMediaVO {

    private String posterUrl;

    @Builder.Default
    private List<String> galleryUrls = Collections.emptyList();
}
