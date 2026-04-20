package com.drinkindev.moviedataanalysis.infra.cache;

import java.time.Duration;

public final class CacheTtlConstants {

    public static final Duration MOVIE_DETAIL = Duration.ofMinutes(30);
    public static final Duration MOVIE_CREDITS = Duration.ofMinutes(30);
    public static final Duration MOVIE_MEDIA = Duration.ofHours(1);
    public static final Duration DICTIONARY = Duration.ofHours(12);
    public static final Duration SEARCH_RESULT = Duration.ofMinutes(10);
    public static final Duration REVIEW = Duration.ofMinutes(5);
    public static final Duration RANKING = Duration.ofMinutes(30);
    public static final Duration RECOMMENDATION = Duration.ofMinutes(30);
    public static final Duration ANALYTICS = Duration.ofHours(1);
    public static final Duration AUTH_LOGIN_FAIL = Duration.ofMinutes(15);
    public static final Duration TASK_IDEMPOTENCY = Duration.ofMinutes(10);
    public static final Duration TASK_LOCK = Duration.ofMinutes(5);
    public static final Duration TASK_PROGRESS = Duration.ofHours(2);

    private CacheTtlConstants() {
    }
}
