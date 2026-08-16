package com.scopilot.service;

import com.scopilot.entity.Project;
import com.scopilot.entity.enums.ProjectStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkloadStatusTest {

    @Test
    void onlyActiveNonDeletedProjectsCountTowardWorkload() {
        assertTrue(project(ProjectStatus.ACTIVE, null).countsTowardWorkload());
        assertFalse(project(ProjectStatus.CANCELLED, null).countsTowardWorkload());
        assertFalse(project(ProjectStatus.COMPLETED, null).countsTowardWorkload());
        assertFalse(project(ProjectStatus.REJECTED, null).countsTowardWorkload());
        assertFalse(project(ProjectStatus.ANALYZED, null).countsTowardWorkload());
        assertFalse(project(ProjectStatus.NEGOTIATION, null).countsTowardWorkload());
        assertFalse(project(ProjectStatus.ACTIVE, Instant.now()).countsTowardWorkload());
    }

    private Project project(ProjectStatus status, Instant deletedAt) {
        Project project = new Project();
        project.setProjectStatus(status);
        project.setDeletedAt(deletedAt);
        return project;
    }
}
