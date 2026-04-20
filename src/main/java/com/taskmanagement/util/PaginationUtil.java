package com.taskmanagement.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds {@link Pageable} from request query params with safe defaults (Phase 6).
 */
public final class PaginationUtil {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    private PaginationUtil() {
    }

    /**
     * @param sort optional, e.g. {@code "createdAt,desc"} or {@code "title,asc,priority,desc"}
     */
    public static Pageable createPageable(int page, int size, String sort) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort sortObj = parseSort(sort);
        return PageRequest.of(safePage, safeSize, sortObj);
    }

    private static Sort parseSort(String sortParam) {
        if (sortParam == null || sortParam.isBlank()) {
            return Sort.by(Sort.Order.desc("createdAt"));
        }
        String[] parts = sortParam.split(",");
        List<Sort.Order> orders = new ArrayList<>();
        int i = 0;
        while (i < parts.length) {
            String prop = parts[i++].trim();
            if (prop.isEmpty()) {
                continue;
            }
            Sort.Direction dir = Sort.Direction.ASC;
            if (i < parts.length && isDirectionToken(parts[i].trim())) {
                dir = Sort.Direction.fromString(parts[i++].trim());
            }
            orders.add(new Sort.Order(dir, prop));
        }
        if (orders.isEmpty()) {
            return Sort.by(Sort.Order.desc("createdAt"));
        }
        return Sort.by(orders);
    }

    private static boolean isDirectionToken(String token) {
        return "asc".equalsIgnoreCase(token) || "desc".equalsIgnoreCase(token);
    }
}
