package ma.um6p.confsub.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Decision of the PC chair on a submission (FR-DEC-02).
 * Authors see it only when the conference is in phase DECISIONS_PUBLISHED (FR-DEC-04).
 */
@Entity
@Table(name = "decisions")
public class Decision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", unique = true)
    private Submission submission;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private DecisionOutcome outcome;

    @Column(length = 2000)
    private String comment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    @Column(nullable = false)
    private LocalDateTime decidedAt;

    protected Decision() {
    }

    public Decision(Submission submission) {
        this.submission = submission;
    }

    @PrePersist
    @PreUpdate
    void onSave() {
        this.decidedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Submission getSubmission() { return submission; }

    public DecisionOutcome getOutcome() { return outcome; }
    public void setOutcome(DecisionOutcome outcome) { this.outcome = outcome; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public User getDecidedBy() { return decidedBy; }
    public void setDecidedBy(User decidedBy) { this.decidedBy = decidedBy; }

    public LocalDateTime getDecidedAt() { return decidedAt; }
}
