package com.scopilot.dto;

import com.scopilot.entity.enums.SkillLevel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public class FreelancerDtos {

    public record SkillDto(Long id, String skillName, SkillLevel level) {
    }

    public record SkillUpdateDto(
            @NotBlank String skillName,
            @NotNull SkillLevel level
    ) {
    }

    public record FreelancerDto(
            Long id,
            String name,
            String email,
            Double availableHoursPerWeek,
            Instant createdAt,
            List<SkillDto> skills
    ) {
    }

    public record FreelancerUpdateRequest(
            @NotBlank String name,
            @Email @NotBlank String email,
            @NotNull @Min(1) Double availableHoursPerWeek,
            List<SkillUpdateDto> skills
    ) {
    }
}
