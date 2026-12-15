package com.sentinelai.backend.common.util;

import com.sentinelai.backend.common.constants.AppConstants;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Every module's controller builds its {@link Pageable} through here instead
 * of calling {@code PageRequest.of(...)} directly, so pagination defaults and
 * the max-page-size ceiling stay consistent platform-wide (and configurable
 * in one place via {@link AppConstants}).
 */
public final class PageRequestUtils {

    private PageRequestUtils() {
        // utility class
    }

    public static Pageable of(Integer page, Integer pageSize) {
        return of(page, pageSize, AppConstants.DEFAULT_SORT_FIELD, AppConstants.SORT_DIRECTION_DESC);
    }

    public static Pageable of(Integer page, Integer pageSize, String sortField, String sortDirection) {
        int safePage = (page == null || page < 0) ? AppConstants.DEFAULT_PAGE : page;
        int safeSize = (pageSize == null || pageSize <= 0)
                ? AppConstants.DEFAULT_PAGE_SIZE
                : Math.min(pageSize, AppConstants.MAX_PAGE_SIZE);

        String field = (sortField == null || sortField.isBlank()) ? AppConstants.DEFAULT_SORT_FIELD : sortField;
        Sort.Direction direction = AppConstants.SORT_DIRECTION_ASC.equalsIgnoreCase(sortDirection)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        return PageRequest.of(safePage, safeSize, Sort.by(direction, field));
    }
}
