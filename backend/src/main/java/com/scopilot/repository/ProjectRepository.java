package com.scopilot.repository;

import com.scopilot.entity.Project;
import com.scopilot.entity.enums.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByFreelancerIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long freelancerId);

    List<Project> findByFreelancerIdAndProjectStatusAndDeletedAtIsNull(Long freelancerId, ProjectStatus status);

    Optional<Project> findByIdAndFreelancerIdAndDeletedAtIsNull(Long id, Long freelancerId);
}
