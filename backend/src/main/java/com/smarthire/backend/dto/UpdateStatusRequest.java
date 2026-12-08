package com.smarthire.backend.dto;

import com.smarthire.backend.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateStatusRequest {
    @NotNull(message = "Status is required")
    private ApplicationStatus status;
}
