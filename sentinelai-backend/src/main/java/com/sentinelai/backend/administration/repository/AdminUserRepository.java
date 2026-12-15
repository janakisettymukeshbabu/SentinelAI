package com.sentinelai.backend.administration.repository;

import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Administration needs filtered/paginated search and per-role/status counts
 * over {@code User} (Module 1's entity) that {@code UserRepository} doesn't
 * expose - rather than adding methods to that interface (a Module 1 file),
 * this class talks to the same {@code "users"} collection directly via
 * {@code MongoTemplate}, exactly the same cross-cutting pattern already used
 * by {@code DashboardRepository} (Module 7). No Module 1 file is read from
 * or written to except the shared collection itself.
 */
@Repository
@RequiredArgsConstructor
public class AdminUserRepository {

    private final MongoTemplate mongoTemplate;

    public Page<User> search(UserRole role,
                              UserStatus status,
                              String department,
                              Boolean mfaEnabled,
                              String searchText,
                              Pageable pageable) {

        List<Criteria> conditions = new ArrayList<>();
        conditions.add(Criteria.where("deleted").is(false));

        if (role != null) {
            conditions.add(Criteria.where("role").is(role.name()));
        }
        if (status != null) {
            conditions.add(Criteria.where("status").is(status.name()));
        }
        if (department != null && !department.isBlank()) {
            conditions.add(Criteria.where("department").is(department));
        }
        if (mfaEnabled != null) {
            conditions.add(Criteria.where("mfaEnabled").is(mfaEnabled));
        }
        if (searchText != null && !searchText.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(searchText), Pattern.CASE_INSENSITIVE);
            conditions.add(new Criteria().orOperator(
                    Criteria.where("name").regex(pattern),
                    Criteria.where("email").regex(pattern),
                    Criteria.where("department").regex(pattern)
            ));
        }

        Criteria root = new Criteria().andOperator(conditions.toArray(new Criteria[0]));

        Query query = Query.query(root).with(pageable);
        long total = mongoTemplate.count(Query.query(root), User.class);

        return new PageImpl<>(mongoTemplate.find(query, User.class), pageable, total);
    }

    public long countByStatus(UserStatus status) {
        Query query = Query.query(Criteria.where("deleted").is(false).and("status").is(status.name()));
        return mongoTemplate.count(query, User.class);
    }

    public long countByRole(UserRole role) {
        Query query = Query.query(Criteria.where("deleted").is(false).and("role").is(role.name()));
        return mongoTemplate.count(query, User.class);
    }

    public long countByMfaEnabled(boolean mfaEnabled) {
        Query query = Query.query(Criteria.where("deleted").is(false).and("mfaEnabled").is(mfaEnabled));
        return mongoTemplate.count(query, User.class);
    }

    public long countActive() {
        Query query = Query.query(Criteria.where("deleted").is(false));
        return mongoTemplate.count(query, User.class);
    }
}
