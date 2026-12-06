package ma.um6p.confsub.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * A double-blind review (FR-REV-03).
 * Authors only see score, confidence and commentsToAuthors, never the reviewer (FR-REV-07).
 */
@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", unique = true)
    private Assignment assignment;

    @Column(nullable = false)
    private int score;               // -2 .. +2

    @Column(nullable = false)
    private int confidence;          // 1 .. 5

    @Column(nullable = false, length = 5000)
    private String commentsToAuthors;

    @Column(length = 5000)
    private String confidentialComments;   // only for the PC

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected Review() {
    }

    public Review(Assignment assignment) {
        this.assignment = assignment;
    }

    @PrePersist
    void onCreate() {
        this.submittedAt = LocalDateTime.now();
        this.updatedAt = this.submittedAt;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Assignment getAssignment() { return assignment; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public int getConfidence() { return confidence; }
    public void setConfidence(int confidence) { this.confidence = confidence; }

    public String getCommentsToAuthors() { return commentsToAuthors; }
    public void setCommentsToAuthors(String commentsToAuthors) { this.commentsToAuthors = commentsToAuthors; }

    public String getConfidentialComments() { return confidentialComments; }
    public void setConfidentialComments(String confidentialComments) { this.confidentialComments = confidentialComments; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
