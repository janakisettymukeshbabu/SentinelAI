package com.sentinelai.backend.user.bootstrap;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.UserRecord;
import com.sentinelai.backend.user.model.RoleDefaults;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Locale;

/**
 * One-time bootstrap runner for initial platform accounts.
 *
 * <p>Security guarantees:
 * <ul>
 *   <li>Disabled by default unless explicitly enabled via {@code app.bootstrap.enabled=true}.</li>
 *   <li>Contains zero hardcoded or default passwords; credentials must be explicitly
 *       provided via environment variables and meet minimum length requirements (12+ chars).</li>
 *   <li>Protected by both {@code userRepository.count() == 0} and a persistent
 *       {@link BootstrapState} marker in MongoDB so bootstrap accounts are never
 *       recreated on later restarts even if accounts are modified or deleted.</li>
 *   <li>Never logs passwords or credentials.</li>
 * </ul></p>
 */
@Component
public class SuperAdminBootstrapRunner implements CommandLineRunner {

    static final String BOOTSTRAP_MARKER_ID = "initial_users_bootstrap";
    private static final int MIN_BOOTSTRAP_PASSWORD_LENGTH = 12;

    private static final Logger log = LoggerFactory.getLogger(SuperAdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final BootstrapStateRepository bootstrapStateRepository;
    private final PasswordEncoder passwordEncoder;

    private final boolean bootstrapEnabled;
    private final String superAdminEmail;
    private final String superAdminPassword;
    private final String adminEmail;
    private final String adminPassword;
    private final String solverEmail;
    private final String solverPassword;

    @Autowired
    public SuperAdminBootstrapRunner(
            UserRepository userRepository,
            BootstrapStateRepository bootstrapStateRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.enabled:false}") boolean bootstrapEnabled,
            @Value("${app.bootstrap.super-admin-email:superadmin@sentinelai.com}") String superAdminEmail,
            @Value("${app.bootstrap.super-admin-password:}") String superAdminPassword,
            @Value("${app.bootstrap.admin-email:admin@sentinelai.com}") String adminEmail,
            @Value("${app.bootstrap.admin-password:}") String adminPassword,
            @Value("${app.bootstrap.solver-email:solver@sentinelai.com}") String solverEmail,
            @Value("${app.bootstrap.solver-password:}") String solverPassword) {
        this.userRepository = userRepository;
        this.bootstrapStateRepository = bootstrapStateRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapEnabled = bootstrapEnabled;
        this.superAdminEmail = superAdminEmail;
        this.superAdminPassword = superAdminPassword;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.solverEmail = solverEmail;
        this.solverPassword = solverPassword;
    }

    @Override
    public void run(String... args) {
        if (!bootstrapEnabled) {
            log.debug("Bootstrap runner is disabled (app.bootstrap.enabled=false).");
            return;
        }

        if (bootstrapStateRepository.existsById(BOOTSTRAP_MARKER_ID)) {
            log.debug("Initial bootstrap marker already present; skipping bootstrap to prevent account recreation.");
            return;
        }

        if (userRepository.count() > 0) {
            log.info("Users collection is non-empty; recording bootstrap completion marker without modifying accounts.");
            bootstrapStateRepository.save(new BootstrapState(BOOTSTRAP_MARKER_ID, Instant.now()));
            return;
        }

        int created = 0;
        created += createBootstrapUserIfConfigured(
                superAdminEmail,
                superAdminPassword,
                "System Super Admin",
                UserRole.SUPER_ADMIN,
                null
        ) ? 1 : 0;

        created += createBootstrapUserIfConfigured(
                adminEmail,
                adminPassword,
                "System Administrator",
                UserRole.ADMIN,
                null
        ) ? 1 : 0;

        created += createBootstrapUserIfConfigured(
                solverEmail,
                solverPassword,
                "Lead Remediation Solver",
                UserRole.ISSUE_SOLVER,
                "Security Operations"
        ) ? 1 : 0;

        if (created > 0) {
            bootstrapStateRepository.save(new BootstrapState(BOOTSTRAP_MARKER_ID, Instant.now()));
            log.info("Bootstrap: initialized {} bootstrap account(s) and locked bootstrap marker.", created);
        } else {
            log.warn("Bootstrap enabled on empty database, but no valid bootstrap passwords (>= {} chars) were provided in environment variables.",
                    MIN_BOOTSTRAP_PASSWORD_LENGTH);
        }
    }

    private boolean createBootstrapUserIfConfigured(
            String email,
            String rawPassword,
            String displayName,
            UserRole role,
            String department) {
        if (email == null || email.isBlank()) {
            return false;
        }
        if (rawPassword == null || rawPassword.isBlank()) {
            log.warn("Bootstrap skipped for role {}: no password configured in environment.", role);
            return false;
        }
        if (rawPassword.length() < MIN_BOOTSTRAP_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    "Bootstrap password for role " + role + " must be at least " + MIN_BOOTSTRAP_PASSWORD_LENGTH + " characters long.");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailLower(normalizedEmail)) {
            log.info("Bootstrap skipped for {}: account record already exists.", normalizedEmail);
            return false;
        }

        User user = new User();
        user.setName(displayName);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setPermissions(RoleDefaults.forRole(role));
        user.setStatus(UserStatus.ACTIVE);
        user.setDepartment(department);
        user.setMfaEnabled(false);
        userRepository.save(user);

        createFirebaseUserIfPossible(normalizedEmail, rawPassword, displayName);
        return true;
    }

    private void createFirebaseUserIfPossible(String email, String password, String name) {
        if (FirebaseApp.getApps().isEmpty()) {
            return;
        }
        try {
            UserRecord.CreateRequest request = new UserRecord.CreateRequest()
                    .setEmail(email)
                    .setPassword(password)
                    .setDisplayName(name)
                    .setEmailVerified(true);
            FirebaseAuth.getInstance().createUser(request);
            log.info("Bootstrap: created Firebase Auth identity for {}", email);
        } catch (Exception e) {
            log.warn("Bootstrap: skipped Firebase Auth user creation for {} ({})", email, e.getMessage());
        }
    }
}
