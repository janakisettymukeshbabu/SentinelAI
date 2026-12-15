package com.sentinelai.backend.common.util;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Year;

import static org.springframework.data.mongodb.core.query.Criteria.where;

/**
 * Generates atomic, monotonically increasing sequence numbers backed by
 * {@link DatabaseSequence}, and formats them into the human-readable
 * business IDs the frontend displays (e.g. {@code INC-2026-0001},
 * {@code VULN-2026-0001}, {@code AST-0001}).
 *
 * <p>Every module needing a display ID depends on this instead of
 * reimplementing its own counter, so ID formatting stays consistent and
 * concurrency-safe (backed by Mongo's atomic {@code findAndModify}).</p>
 */
@Service
@RequiredArgsConstructor
public class SequenceGeneratorService {

    private final MongoOperations mongoOperations;

    /**
     * Returns the next value for the given counter name, creating the
     * counter starting at 1 if it doesn't exist yet.
     */
    public long nextValue(String sequenceName) {
        DatabaseSequence counter = mongoOperations.findAndModify(
                Query.query(where("_id").is(sequenceName)),
                new Update().inc("seq", 1),
                FindAndModifyOptions.options().returnNew(true).upsert(true),
                DatabaseSequence.class);

        return counter != null ? counter.getSeq() : 1;
    }

    /**
     * Formats a next value as {@code PREFIX-YEAR-0001}, e.g. {@code "INC-2026-0001"}.
     * Use for entities whose display ID should reset numbering per calendar year.
     */
    public String nextFormattedId(String sequenceName, String prefix) {
        long value = nextValue(sequenceName);
        return "%s-%d-%04d".formatted(prefix, Year.now().getValue(), value);
    }

    /**
     * Formats a next value as {@code PREFIX-0001} with no year component, e.g.
     * {@code "AST-0001"}. Use for entities whose numbering should not reset
     * annually (assets, users, policies).
     */
    public String nextFormattedIdWithoutYear(String sequenceName, String prefix) {
        long value = nextValue(sequenceName);
        return "%s-%04d".formatted(prefix, value);
    }
}
