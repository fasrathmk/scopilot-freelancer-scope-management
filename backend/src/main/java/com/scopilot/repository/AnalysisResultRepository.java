package com.scopilot.repository;

import com.scopilot.entity.AnalysisResult;
import com.scopilot.entity.enums.AnalysisType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, Long> {

    Optional<AnalysisResult> findTopByProjectIdAndAnalysisTypeOrderByCreatedAtDesc(Long projectId, AnalysisType analysisType);
}
