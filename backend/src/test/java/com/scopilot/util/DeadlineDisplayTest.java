package com.scopilot.util;

import com.scopilot.entity.enums.ProjectStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeadlineDisplayTest {

    @Test
    void remainingDaysUsesCalendarDates() {
        assertEquals(2, DeadlineDisplay.daysUntil(LocalDate.now().plusDays(2)));
        assertEquals(0, DeadlineDisplay.daysUntil(LocalDate.now()));
        assertEquals(-1, DeadlineDisplay.daysUntil(LocalDate.now().minusDays(1)));
    }

    @Test
    void remainingLabelIsDynamic() {
        assertEquals("2 days left", DeadlineDisplay.remainingLabel(LocalDate.now().plusDays(2)));
        assertEquals("Due today", DeadlineDisplay.remainingLabel(LocalDate.now()));
        assertEquals("1 day overdue", DeadlineDisplay.remainingLabel(LocalDate.now().minusDays(1)));
    }

    @Test
    void attentionReasonDoesNotHardcodeWithinThreeDays() {
        assertEquals("Due in 2 days", DeadlineDisplay.attentionReason(LocalDate.now().plusDays(2)));
        assertEquals("Due today", DeadlineDisplay.attentionReason(LocalDate.now()));
        assertEquals("Due in 1 day", DeadlineDisplay.attentionReason(LocalDate.now().plusDays(1)));
        assertEquals("Deadline passed — 3 days overdue", DeadlineDisplay.attentionReason(LocalDate.now().minusDays(3)));
    }

    @Test
    void priorityFollowsDeadlineProximity() {
        assertEquals("CRITICAL", DeadlineDisplay.priority(LocalDate.now().minusDays(1)));
        assertEquals("HIGH", DeadlineDisplay.priority(LocalDate.now()));
        assertEquals("HIGH", DeadlineDisplay.priority(LocalDate.now().plusDays(1)));
        assertEquals("MEDIUM", DeadlineDisplay.priority(LocalDate.now().plusDays(2)));
        assertEquals("MEDIUM", DeadlineDisplay.priority(LocalDate.now().plusDays(3)));
        assertEquals("LOW", DeadlineDisplay.priority(LocalDate.now().plusDays(4)));
    }

    @Test
    void displayStatusForActiveProjects() {
        assertEquals("OVERDUE", DeadlineDisplay.displayStatus(ProjectStatus.ACTIVE, LocalDate.now().minusDays(1)));
        assertEquals("DUE_TODAY", DeadlineDisplay.displayStatus(ProjectStatus.ACTIVE, LocalDate.now()));
        assertEquals("ACTIVE", DeadlineDisplay.displayStatus(ProjectStatus.ACTIVE, LocalDate.now().plusDays(2)));
        assertEquals("COMPLETED", DeadlineDisplay.displayStatus(ProjectStatus.COMPLETED, LocalDate.now().minusDays(1)));
        assertEquals("NEGOTIATION", DeadlineDisplay.displayStatus(ProjectStatus.NEGOTIATION, LocalDate.now()));
    }
}
