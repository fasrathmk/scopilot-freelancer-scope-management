package com.scopilot.entity;

import com.scopilot.entity.enums.AdditionalScopeRecommendation;
import com.scopilot.entity.enums.RequestClassification;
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
@Table(name = "client_requests")
public class ClientRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    private RequestClassification aiClassification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestClassification finalClassification;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Column(columnDefinition = "TEXT")
    private String detectedScopeItems;

    private Integer revisionNumber;

    private Double estimatedAdditionalHours;

    @Enumerated(EnumType.STRING)
    private AdditionalScopeRecommendation additionalScopeRecommendation;

    private Double currentWorkload;

    private Double projectedWorkload;

    @Column(columnDefinition = "TEXT")
    private String risksJson;

    @Column(columnDefinition = "TEXT")
    private String suggestionsJson;

    @Column(columnDefinition = "TEXT")
    private String suggestedReply;

    @Column(columnDefinition = "TEXT")
    private String suggestedAction;

    @Column(nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
