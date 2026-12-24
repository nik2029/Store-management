package com.storesphere.common.api;

import com.storesphere.common.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Prevents arbitrary property / JPQL injection and unbounded page sizes on collection queries.
 */
public final class SortValidator {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private SortValidator() {
    }

    public static Pageable toSafePageable(
            int page,
            int size,
            String sortParam,
            Set<String> allowedSortFields,
            Sort defaultSort
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        if (sortParam == null || sortParam.isBlank()) {
            return PageRequest.of(safePage, safeSize, defaultSort);
        }

        List<Sort.Order> orders = new ArrayList<>();
        String[] segments = sortParam.split(";");
        for (String segment : segments) {
            String trimmed = segment.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = trimmed.split(",");
            String field = parts[0].trim();
            if (!allowedSortFields.contains(field)) {
                throw new BadRequestException(
                        "INVALID_SORT_FIELD",
                        "Sort field '" + field + "' is not permitted. Allowed fields: " + allowedSortFields
                );
            }
            Sort.Direction direction = Sort.Direction.ASC;
            if (parts.length > 1) {
                String dirRaw = parts[1].trim().toUpperCase();
                if (!dirRaw.equals("ASC") && !dirRaw.equals("DESC")) {
                    throw new BadRequestException(
                            "INVALID_SORT_DIRECTION",
                            "Sort direction must be 'asc' or 'desc', got '" + parts[1].trim() + "'"
                    );
                }
                direction = Sort.Direction.valueOf(dirRaw);
            }
            orders.add(new Sort.Order(direction, field));
        }

        Sort resolvedSort = orders.isEmpty() ? defaultSort : Sort.by(orders);
        return PageRequest.of(safePage, safeSize, resolvedSort);
    }
}
