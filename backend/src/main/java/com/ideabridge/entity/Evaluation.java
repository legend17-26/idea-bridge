package com.ideabridge.entity;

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
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "evaluations",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_evaluations_idea_evaluator",
                columnNames = {"idea_id", "evaluator_id"}
        )
)
public class Evaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idea_id", nullable = false)
    private Idea idea;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluator_id", nullable = false)
    private User evaluator;

    @Column(name = "originality_score", nullable = false, columnDefinition = "TINYINT")
    private Integer originalityScore;

    @Column(name = "feasibility_score", nullable = false, columnDefinition = "TINYINT")
    private Integer feasibilityScore;

    @Column(name = "usefulness_score", nullable = false, columnDefinition = "TINYINT")
    private Integer usefulnessScore;

    @Column(name = "impact_score", nullable = false, columnDefinition = "TINYINT")
    private Integer impactScore;

    @Column(name = "weighted_score", nullable = false, precision = 4, scale = 2)
    private BigDecimal weightedScore;

    @Column(name = "feedback", columnDefinition = "TEXT")
    private String feedback;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", nullable = false, length = 20)
    private ModerationStatus moderationStatus = ModerationStatus.VISIBLE;

    @Column(name = "moderation_reason", length = 500)
    private String moderationReason;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @Column(name = "moderated_by")
    private Long moderatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Evaluation() {
    }

    public Evaluation(
            Idea idea,
            User evaluator,
            Integer originalityScore,
            Integer feasibilityScore,
            Integer usefulnessScore,
            Integer impactScore,
            BigDecimal weightedScore,
            String feedback
    ) {
        this.idea = idea;
        this.evaluator = evaluator;
        this.originalityScore = originalityScore;
        this.feasibilityScore = feasibilityScore;
        this.usefulnessScore = usefulnessScore;
        this.impactScore = impactScore;
        this.weightedScore = weightedScore;
        this.feedback = feedback;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.moderationStatus == null) {
            this.moderationStatus = ModerationStatus.VISIBLE;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Idea getIdea() {
        return idea;
    }

    public void setIdea(Idea idea) {
        this.idea = idea;
    }

    public User getEvaluator() {
        return evaluator;
    }

    public void setEvaluator(User evaluator) {
        this.evaluator = evaluator;
    }

    public Integer getOriginalityScore() {
        return originalityScore;
    }

    public void setOriginalityScore(Integer originalityScore) {
        this.originalityScore = originalityScore;
    }

    public Integer getFeasibilityScore() {
        return feasibilityScore;
    }

    public void setFeasibilityScore(Integer feasibilityScore) {
        this.feasibilityScore = feasibilityScore;
    }

    public Integer getUsefulnessScore() {
        return usefulnessScore;
    }

    public void setUsefulnessScore(Integer usefulnessScore) {
        this.usefulnessScore = usefulnessScore;
    }

    public Integer getImpactScore() {
        return impactScore;
    }

    public void setImpactScore(Integer impactScore) {
        this.impactScore = impactScore;
    }

    public BigDecimal getWeightedScore() {
        return weightedScore;
    }

    public void setWeightedScore(BigDecimal weightedScore) {
        this.weightedScore = weightedScore;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public ModerationStatus getModerationStatus() {
        return moderationStatus;
    }

    public void setModerationStatus(ModerationStatus moderationStatus) {
        this.moderationStatus = moderationStatus != null ? moderationStatus : ModerationStatus.VISIBLE;
    }

    public String getModerationReason() {
        return moderationReason;
    }

    public void setModerationReason(String moderationReason) {
        this.moderationReason = moderationReason;
    }

    public Instant getModeratedAt() {
        return moderatedAt;
    }

    public void setModeratedAt(Instant moderatedAt) {
        this.moderatedAt = moderatedAt;
    }

    public Long getModeratedBy() {
        return moderatedBy;
    }

    public void setModeratedBy(Long moderatedBy) {
        this.moderatedBy = moderatedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
