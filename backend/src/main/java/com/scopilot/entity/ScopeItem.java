package com.scopilot.entity;

import com.scopilot.entity.enums.ScopeItemType;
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
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "scope_items")
public class ScopeItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scope_version_id")
    private ScopeVersion scopeVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ScopeItemType itemType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;
}
