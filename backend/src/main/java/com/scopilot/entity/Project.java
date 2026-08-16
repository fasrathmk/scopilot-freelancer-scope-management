package com.scopilot.entity;

import com.scopilot.entity.enums.BudgetAssessment;
import com.scopilot.entity.enums.Complexity;
import com.scopilot.entity.enums.DeadlineAssessment;
import com.scopilot.entity.enums.FeasibilityRecommendation;
import com.scopilot.entity.enums.ProjectStatus;
import com.scopilot.entity.enums.ServiceType;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "freelancer_id")
    private Freelancer freelancer;

    @Column(nullable = false)
    private String clientName;

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceType serviceType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String originalBrief;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal budget;

    @Column(nullable = false)
    private LocalDate deadline;

    private Double estimatedHours;

    private Double actualHours;

    @Enumerated(EnumType.STRING)
    private Complexity complexity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProjectStatus projectStatus = ProjectStatus.DRAFT;

    private Integer feasibilityScore;

    @Enumerated(EnumType.STRING)
    private FeasibilityRecommendation feasibilityRecommendation;

    @Enumerated(EnumType.STRING)
    private BudgetAssessment budgetAssessment;

    @Enumerated(EnumType.STRING)
    private DeadlineAssessment deadlineAssessment;

    private Integer revisionLimit;

    @Column(nullable = false, columnDefinition = "boolean default false not null")
    private boolean unlimitedRevisions = false;

    @Column(nullable = false)
    private Integer revisionsUsed = 0;

    private Integer conceptLimit;

    @Column(columnDefinition = "TEXT")
    private String expectedDeliverables;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant acceptedAt;

    private Instant completedAt;

    private Instant cancelledAt;

    private String cancellationReason;

    private Instant deletedAt;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("versionNumber ASC")
    private List<ScopeVersion> scopeVersions = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<ClientRequest> clientRequests = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC")
    private List<AnalysisResult> analysisResults = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (revisionsUsed == null) {
            revisionsUsed = 0;
        }
        if (projectStatus == null) {
            projectStatus = ProjectStatus.DRAFT;
        }
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public boolean countsTowardWorkload() {
        return !isDeleted() && projectStatus == ProjectStatus.ACTIVE;
    }
}
