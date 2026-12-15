package com.sentinelai.backend.administration.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data
@Document(collection = "settings")
public class Settings {
    @Id
    private String id;
    private boolean mfaEnforced;
    private int sessionTimeout; // in minutes
    private Instant updatedAt;
}