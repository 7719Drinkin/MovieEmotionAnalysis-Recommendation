package com.drinkindev.moviedataanalysis.infra.cache;

public final class RedisKeys {

    private RedisKeys() {
    }

    public static String movieDetail(Long movieId) {
        return "movie:detail:" + movieId;
    }

    public static String moviePage(String hash) {
        return "movie:page:" + hash;
    }

    public static String analyticsOverview() {
        return "analytics:overview";
    }

    public static String analyticsRanking(String hash) {
        return "analytics:ranking:" + hash;
    }

    public static String recommendationForUser(Long userId) {
        return "rec:user:" + userId;
    }

    public static String similarMovies(Long movieId) {
        return "rec:similar:" + movieId;
    }

    public static String taskMutex(String taskType, String resourceKey) {
        return "task:mutex:" + taskType + ":" + resourceKey;
    }

    public static String taskCallbackDedup(String jobType, String runId, String eventType) {
        return "task:callback:dedup:" + jobType + ":" + runId + ":" + eventType;
    }
}
