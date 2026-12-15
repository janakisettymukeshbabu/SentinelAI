package com.sentinelai.backend.administration.service;

import com.sentinelai.backend.administration.model.Settings;
import com.sentinelai.backend.administration.repository.SettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SettingsService {
    private final SettingsRepository settingsRepository;

    public Settings getSettings() {
        List<Settings> all = settingsRepository.findAll();
        if (all.isEmpty()) {
            Settings defaultSettings = new Settings();
            defaultSettings.setMfaEnforced(false);
            defaultSettings.setSessionTimeout(30);
            defaultSettings.setUpdatedAt(Instant.now());
            return settingsRepository.save(defaultSettings);
        }
        return all.get(0);
    }

    public Settings updateSettings(Settings updatedSettings) {
        Settings existing = getSettings();
        existing.setMfaEnforced(updatedSettings.isMfaEnforced());
        existing.setSessionTimeout(updatedSettings.getSessionTimeout());
        existing.setUpdatedAt(Instant.now());
        return settingsRepository.save(existing);
    }
}