package com.drinkindev.moviedataanalysis.common.page;

public record PageRequest(long pageNo, long pageSize) {

    private static final long DEFAULT_PAGE_NO = 1;
    private static final long DEFAULT_PAGE_SIZE = 10;
    private static final long MAX_PAGE_SIZE = 100;

    public static PageRequest of(Long pageNo, Long pageSize) {
        long normalizedPageNo = pageNo == null || pageNo < 1 ? DEFAULT_PAGE_NO : pageNo;
        long normalizedPageSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : pageSize;
        normalizedPageSize = Math.min(normalizedPageSize, MAX_PAGE_SIZE);
        return new PageRequest(normalizedPageNo, normalizedPageSize);
    }

    public long offset() {
        return (pageNo - 1) * pageSize;
    }
}
