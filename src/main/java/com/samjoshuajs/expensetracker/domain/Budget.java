package com.samjoshuajs.expensetracker.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;

/**
 * A spending limit for one category in one month. One row per category per
 * month, enforced by a unique constraint.
 */
@Entity
@Table(
        name = "budgets",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_budgets_category_month", columnNames = {"category", "budget_month"}),
        indexes = @Index(name = "idx_budgets_month", columnList = "budget_month"))
public class Budget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category", nullable = false, length = 40)
    private String category;

    @Column(name = "budget_month", nullable = false)
    private YearMonth month;

    @Column(name = "monthly_limit", nullable = false, precision = 14, scale = 2)
    private BigDecimal limit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Budget() {
        // for JPA
    }

    public Budget(String category, YearMonth month, BigDecimal limit) {
        this.category = category;
        this.month = month;
        this.limit = limit;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateFrom(String category, YearMonth month, BigDecimal limit) {
        this.category = category;
        this.month = month;
        this.limit = limit;
    }

    public Long getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public YearMonth getMonth() {
        return month;
    }

    public BigDecimal getLimit() {
        return limit;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
