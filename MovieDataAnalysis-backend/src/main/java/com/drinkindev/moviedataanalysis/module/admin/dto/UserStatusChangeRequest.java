package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.Size;

public record UserStatusChangeRequest(
        @Size(max = 255) String reason) {
}
