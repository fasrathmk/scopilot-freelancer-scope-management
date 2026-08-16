package com.scopilot.dto;

import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ScopeItemType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class ScopeDtos {

    public record ScopeItemDto(
            Long id,
            ScopeItemType itemType,
            String description
    ) {
    }

    public record ScopeVersionDto(
            Long id,
            Integer versionNumber,
            String label,
            BigDecimal budget,
            LocalDate deadline,
            Integer revisionLimit,
            boolean unlimitedRevisions,
            Integer conceptLimit,
            Instant createdAt,
            String reasonForChange,
            Long relatedClientRequestId,
            List<ScopeItemDto> items,
            List<String> addedItems,
            List<String> removedItems
    ) {
    }

    public record ScopeDnaDto(
            Long projectId,
            String projectTitle,
            ProjectStatus projectStatus,
            ScopeVersionDto current,
            List<ScopeVersionDto> history
    ) {
    }
}
