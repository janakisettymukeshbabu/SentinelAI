package com.sentinelai.backend.user.bootstrap;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Persistent one-time marker recorded once initial bootstrap completes so
 * bootstrap accounts are never accidentally recreated on future restarts.
 */
@Document(collection = "system_bootstrap")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BootstrapState {

    @Id
    private String id;

    private Instant completedAt;
}
