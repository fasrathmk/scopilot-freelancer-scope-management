package com.scopilot.util;

import com.scopilot.entity.enums.ProjectStatus;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Calendar-day remaining time, deadline display status, and priority.
 * Workflow statuses (draft, analyzed, completed, …) are left unchanged.
 */
public final class DeadlineDisplay {

    private DeadlineDisplay() {
    }

    public static long daysUntil(LocalDate deadline) {
        return ChronoUnit.DAYS.between(LocalDate.now(), deadline);
    }

    public static String remainingLabel(LocalDate deadline) {
        if (deadline == null) {
            return "—";
        }
        long days = daysUntil(deadline);
        if (days < 0) {
            long overdue = Math.abs(days);
            return overdue == 1 ? "1 day overdue" : overdue + " days overdue";
        }
        if (days == 0) {
            return "Due today";
        }
        if (days == 1) {
            return "1 day left";
        }
        return days + " days left";
    }

    public static String attentionReason(LocalDate deadline) {
        if (deadline == null) {
            return "Deadline missing";
        }
        long days = daysUntil(deadline);
        if (days < 0) {
            long overdue = Math.abs(days);
            return overdue == 1 ? "Deadline passed — 1 day overdue" : "Deadline passed — " + overdue + " days overdue";
        }
        if (days == 0) {
            return "Due today";
        }
        if (days == 1) {
            return "Due in 1 day";
        }
        return "Due in " + days + " days";
    }

    public static String displayStatus(ProjectStatus status, LocalDate deadline) {
        if (status != ProjectStatus.ACTIVE || deadline == null) {
            return status == null ? null : status.name();
        }
        long days = daysUntil(deadline);
        if (days < 0) {
            return "OVERDUE";
        }
        if (days == 0) {
            return "DUE_TODAY";
        }
        return "ACTIVE";
    }

    public static String priority(LocalDate deadline) {
        if (deadline == null) {
            return "LOW";
        }
        long days = daysUntil(deadline);
        if (days < 0) {
            return "CRITICAL";
        }
        if (days <= 1) {
            return "HIGH";
        }
        if (days <= 3) {
            return "MEDIUM";
        }
        return "LOW";
    }
}
