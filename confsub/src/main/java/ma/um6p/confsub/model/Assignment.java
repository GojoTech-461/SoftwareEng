package ma.um6p.confsub.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * A reviewer assigned to a submission by the PC chair (FR-ASG-01).
 * The assignment is "completed" when its review exists.
 */
@Entity
@Table(name = "assignments",
       uniqueConstraints = @UniqueConstraint(columnNames = {"submission_id", "reviewer_id"}))
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id")
    private Submission submission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id")
    private User reviewer;

    @Column(nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    // The review written for this assignment (null until the reviewer submits it)
    @OneToOne(mappedBy = "assignment", cascade = CascadeType.ALL, orphanRemoval = true)
    private Review review;

    protected Assignment() {
    }

    public Assignment(Submission submission, User reviewer) {
        this.submission = submission;
        this.reviewer = reviewer;
    }

    @PrePersist
    void onCreate() {
        this.assignedAt = LocalDateTime.now();
    }

    public boolean isCompleted() {
        return review != null;
    }

    public Long getId() { return id; }
    public Submission getSubmission() { return submission; }
    public User getReviewer() { return reviewer; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public Review getReview() { return review; }
    public void setReview(Review review) { this.review = review; }
}
