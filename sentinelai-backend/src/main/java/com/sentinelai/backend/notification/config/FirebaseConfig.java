package com.sentinelai.backend.notification.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

@Configuration
@Slf4j
public class FirebaseConfig {

    @Value("${app.firebase.project-id}")
    private String projectId;

    @Value("${app.firebase.client-email}")
    private String clientEmail;

    @Value("${app.firebase.private-key}")
    private String privateKey;

    @PostConstruct
    public void initialize() {
        try {
            if (FirebaseApp.getApps().isEmpty()) {
                if (projectId == null || projectId.isBlank() ||
                    clientEmail == null || clientEmail.isBlank() ||
                    privateKey == null || privateKey.isBlank()) {
                    throw new IllegalStateException("Missing required Firebase environment variables: FIREBASE_PROJECT_ID, FIREBASE_CLIENT_EMAIL, FIREBASE_PRIVATE_KEY");
                }

                // Handle potential escaped newlines in environment variables
                String formattedPrivateKey = privateKey.replace("\\n", "\n");

                String credentialJson = String.format("""
                        {
                          "type": "service_account",
                          "project_id": "%s",
                          "private_key_id": "unknown",
                          "private_key": "%s",
                          "client_email": "%s",
                          "client_id": "unknown",
                          "auth_uri": "https://accounts.google.com/o/oauth2/auth",
                          "token_uri": "https://oauth2.googleapis.com/token",
                          "auth_provider_x509_cert_url": "https://www.googleapis.com/oauth2/v1/certs",
                          "client_x509_cert_url": "https://www.googleapis.com/robot/v1/metadata/x509/firebase-adminsdk"
                        }
                        """, projectId, formattedPrivateKey, clientEmail);

                ByteArrayInputStream credentialsStream = new ByteArrayInputStream(credentialJson.getBytes(StandardCharsets.UTF_8));

                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(credentialsStream))
                        .setProjectId(projectId)
                        .build();
                FirebaseApp.initializeApp(options);
                log.info("Firebase application has been initialized securely using environment variables.");
            }
        } catch (Exception e) {
            log.error("Failed to initialize Firebase Admin SDK. Reason: {}", e.getMessage());
            throw new RuntimeException("Firebase initialization failed", e);
        }
    }
}
