package com.sentinelai.backend.governance.repository;

import com.sentinelai.backend.governance.model.Policy;
import com.sentinelai.backend.governance.model.PolicyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Accepts typed, already-parsed filter values rather than the
 * {@code PolicyFilterRequest} DTO directly - same convention as every other
 * module's custom repository fragment.
 */
public interface PolicyRepositoryCustom {

    Page<Policy> search(PolicyStatus status,
                         String category,
                         Boolean overdueOnly,
                         String searchText,
                         Pageable pageable);
}
