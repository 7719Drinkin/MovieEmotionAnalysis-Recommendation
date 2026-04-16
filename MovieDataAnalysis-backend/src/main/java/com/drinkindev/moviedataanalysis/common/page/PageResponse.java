package com.drinkindev.moviedataanalysis.common.page;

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
public class PageResponse<T> {

    @Builder.Default
    private long pageNo = 1;

    @Builder.Default
    private long pageSize = 10;

    private long total;

    private long totalPages;

    @Builder.Default
    private List<T> records = Collections.emptyList();

    public static <T> PageResponse<T> of(long pageNo, long pageSize, long total, List<T> records) {
        long totalPages = pageSize <= 0 ? 0 : (long) Math.ceil((double) total / pageSize);
        return PageResponse.<T>builder()
                .pageNo(pageNo)
                .pageSize(pageSize)
                .total(total)
                .totalPages(totalPages)
                .records(records == null ? Collections.emptyList() : records)
                .build();
    }
}
