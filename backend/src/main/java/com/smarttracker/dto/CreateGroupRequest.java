package com.smarttracker.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record CreateGroupRequest(
        @NotBlank(message = "Group name is required") String name,
        String description,
        List<String> memberIds
) {
}
