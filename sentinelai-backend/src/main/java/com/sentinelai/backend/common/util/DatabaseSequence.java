package com.sentinelai.backend.common.util;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Backing store for {@link SequenceGeneratorService}. One document per named
 * counter (e.g. {@code "incident_seq"}, {@code "asset_seq"}) lives in the
 * {@code database_sequences} collection - the standard pattern for
 * auto-increment-style counters in MongoDB, which has no native equivalent
 * of a SQL sequence.
 */
@Document(collection = "database_sequences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseSequence {

    @Id
    private String id;

    private long seq;
}
