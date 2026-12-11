package com.smarttracker.dto;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(
        int status,
        String error,
        String message,
        Instant timestamp,
        List<String> details
) {
}
