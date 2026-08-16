package com.scopilot.repository;

import com.scopilot.entity.ScopeVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScopeVersionRepository extends JpaRepository<ScopeVersion, Long> {

    List<ScopeVersion> findByProjectIdOrderByVersionNumberAsc(Long projectId);

    Optional<ScopeVersion> findTopByProjectIdOrderByVersionNumberDesc(Long projectId);
}
