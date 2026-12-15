package com.sentinelai.backend.ioc.dto.request;

import com.sentinelai.backend.ioc.model.IocType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateIocInvestigationRequest {

    @NotBlank(message = "Incident ID is required.")
    private String incidentId;

    private String iocValue;

    private String value;

    @NotNull(message = "IOC type is required.")
    @Builder.Default
    private IocType iocType = IocType.URL;

    private String solverNotes;

    private String visibility;

    public String getIocValue() {
        if (iocValue != null && !iocValue.isBlank()) {
            return iocValue;
        }
        return value;
    }

    public void setValue(String value) {
        this.value = value;
        if (this.iocValue == null || this.iocValue.isBlank()) {
            this.iocValue = value;
        }
    }

    @jakarta.validation.constraints.AssertTrue(message = "IOC value (e.g. suspicious URL) is required.")
    public boolean isValuePresent() {
        return getIocValue() != null && !getIocValue().trim().isEmpty();
    }
}
