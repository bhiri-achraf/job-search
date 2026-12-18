package com.job.jobsearch.common.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;



// turns ?page=0&size=10&sort=label,asc into a Pageable for the admin lists
public final class Paging {

    public static final int MAX_SIZE = 100;

    private Paging() {
    }

    /**
     * sort looks like "label,asc" or "createdAt,desc".
     * sortable maps the name the front sends to the entity field: any other name uses defaultSort,
     * so a client can never sort on a field we did not choose.
     */
    public static Pageable of(int page, int size, String sort, Map<String, String> sortable, Sort defaultSort) {
        Sort order = defaultSort;
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            String field = sortable.get(parts[0].trim());
            if (field != null) {
                boolean desc = parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc");
                // nullsLast: "salary not specified" never comes first, whatever the direction
                order = Sort.by(new Sort.Order(desc ? Sort.Direction.DESC : Sort.Direction.ASC, field).nullsLast());
            }
        }
        // id last: rows with the same value keep the same order from one page to the next
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_SIZE), order.and(Sort.by("id")));
    }
}
