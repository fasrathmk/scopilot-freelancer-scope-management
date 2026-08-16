package com.scopilot.entity;

import com.scopilot.entity.enums.AnalysisType;
import com.scopilot.entity.enums.BudgetAssessment;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.DeadlineAssessment;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "analysis_results")
public class AnalysisResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalysisType analysisType;

    @Column(columnDefinition = "TEXT")
    private String requirementsJson;

    @Column(columnDefinition = "TEXT")
    private String deliverablesJson;

    @Column(columnDefinition = "TEXT")
    private String missingInformationJson;

    @Enumerated(EnumType.STRING)
    private Complexity complexity;

    private Double estimatedHours;

    @Enumerated(EnumType.STRING)
    private BudgetAssessment budgetAssessment;

    @Enumerated(EnumType.STRING)
    private DeadlineAssessment deadlineAssessment;

    @Column(columnDefinition = "TEXT")
    private String summary;

    private Integer feasibilityScore;

    @Enumerated(EnumType.STRING)
    private FeasibilityRecommendation recommendation;

    private Double currentWorkload;

    private Double projectedWorkload;

    @Column(columnDefinition = "TEXT")
    private String risksJson;

    @Column(columnDefinition = "TEXT")
    private String suggestionsJson;

    private Boolean aiUsed;

    @Column(columnDefinition = "TEXT")
    private String warning;

    @Column(nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
