package com.job.jobsearch.common.web;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(
        List<T> items,
        int page,
        int siz,
        long totalItems
        ,int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> page){
        return new PageResponse<>(
                page.getContent(),
                 page.getNumber(),
                page.getSize(),
                page.getNumberOfElements(),
                page.getTotalPages()

        );
    }
}
