package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.Size;

public record AuditActionRequest(
        @Size(max = 500) String auditRemark
) {
}
