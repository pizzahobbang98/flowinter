package com.flowinter.application.application;

import java.util.UUID;

public record ApplicationInterviewer(
        UUID id,
        String name,
        String email,
        String departmentName,
        String roleTitle
) {
}
