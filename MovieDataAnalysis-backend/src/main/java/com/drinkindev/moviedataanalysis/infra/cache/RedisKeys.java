package com.drinkindev.moviedataanalysis.infra.cache;

public final class RedisKeys {

    private RedisKeys() {
    }

    public static String movieDetail(Long movieId) {
        return "movie:detail:" + movieId;
    }

    public static String movieCredits(Long movieId) {
        return "movie:credits:" + movieId;
    }

    public static String movieMedia(Long movieId) {
        return "movie:media:" + movieId;
    }

    public static String movieSearch(String queryHash) {
        return "movie:search:" + queryHash;
    }

    public static String movieReviews(Long movieId, String sortType, long pageNo, long pageSize) {
        return "movie:reviews:" + movieId + ":" + sortType + ":" + pageNo + ":" + pageSize;
    }

    public static String hotReviews(String scope, int limit) {
        return "review:hot:" + scope + ":" + limit;
    }

    public static String movieRank(String rankType, String timeRange) {
        return "movie:rank:" + rankType + ":" + timeRange;
    }

    public static String dictGenre() {
        return "dict:genre";
    }

    public static String dictTag() {
        return "dict:tag";
    }

    public static String featuredPlaylist(String scene) {
        return "playlist:featured:" + scene;
    }

    public static String analyticsOverview(String dateKey) {
        return "analytics:overview:" + dateKey;
    }

    public static String analyticsGenreDistribution(String dateKey) {
        return "analytics:genre-distribution:" + dateKey;
    }

    public static String analyticsReleaseTrend(String granularity, String dateKey) {
        return "analytics:release-trend:" + granularity + ":" + dateKey;
    }

    public static String analyticsSentimentSummary(String dateKey) {
        return "analytics:sentiment:summary:" + dateKey;
    }

    public static String analyticsMovieSentiment(Long movieId, String dateKey) {
        return "analytics:sentiment:movie:" + movieId + ":" + dateKey;
    }

    public static String hotRecommendation(String scene) {
        return "rec:hot:" + scene;
    }

    public static String recommendationForUser(Long userId) {
        return "rec:user:" + userId;
    }

    public static String similarMovies(Long movieId) {
        return "rec:similar:" + movieId;
    }

    public static String authBlacklist(String tokenId) {
        return "auth:blacklist:" + tokenId;
    }

    public static String authRefresh(String tokenId) {
        return "auth:refresh:" + tokenId;
    }

    public static String authLoginFail(String account) {
        return "auth:login-fail:" + account;
    }

    public static String taskIdempotency(String scope, String key) {
        return "task:idempotency:" + scope + ":" + key;
    }

    public static String taskLock(String taskType, String bizKey) {
        return "task:lock:" + taskType + ":" + bizKey;
    }

    public static String taskProgress(Long jobId, String runId) {
        return "task:progress:" + jobId + ":" + runId;
    }

    public static String taskLastSse(Long jobId, String runId) {
        return "task:sse:last:" + jobId + ":" + runId;
    }
}
