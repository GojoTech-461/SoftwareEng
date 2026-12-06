package ma.um6p.confsub.service;

import ma.um6p.confsub.model.Decision;
import ma.um6p.confsub.model.Submission;

/**
 * One line of the PC chair's submission table (FR-DEC-01).
 */
public class SubmissionSummary {

    private final Submission submission;
    private final int assigned;
    private final int reviewed;
    private final Double averageScore;   // null when there is no review yet
    private final Decision decision;     // null when no decision yet

    public SubmissionSummary(Submission submission, int assigned, int reviewed, Double averageScore, Decision decision) {
        this.submission = submission;
        this.assigned = assigned;
        this.reviewed = reviewed;
        this.averageScore = averageScore;
        this.decision = decision;
    }

    public Submission getSubmission() { return submission; }
    public int getAssigned() { return assigned; }
    public int getReviewed() { return reviewed; }
    public Double getAverageScore() { return averageScore; }
    public Decision getDecision() { return decision; }
}
