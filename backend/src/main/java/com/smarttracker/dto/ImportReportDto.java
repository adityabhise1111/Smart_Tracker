package com.smarttracker.dto;

import java.util.List;

public record ImportReportDto(
        int importedCount,
        int skippedCount,
        List<String> errors
) {
}
