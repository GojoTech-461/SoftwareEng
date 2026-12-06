package ma.um6p.confsub.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.um6p.confsub.model.Review;

/**
 * Data of the review form (FR-REV-03).
 */
public class ReviewForm {

    @NotNull(message = "Choose a score")
    @Min(value = -2, message = "Score must be between -2 and +2")
    @Max(value = 2, message = "Score must be between -2 and +2")
    private Integer score;

    @NotNull(message = "Choose your confidence")
    @Min(value = 1, message = "Confidence must be between 1 and 5")
    @Max(value = 5, message = "Confidence must be between 1 and 5")
    private Integer confidence;

    @NotBlank(message = "Write comments for the authors")
    @Size(max = 5000, message = "Comments must have at most 5000 characters")
    private String commentsToAuthors;

    @Size(max = 5000, message = "Comments must have at most 5000 characters")
    private String confidentialComments;

    public static ReviewForm from(Review r) {
        ReviewForm f = new ReviewForm();
        f.score = r.getScore();
        f.confidence = r.getConfidence();
        f.commentsToAuthors = r.getCommentsToAuthors();
        f.confidentialComments = r.getConfidentialComments();
        return f;
    }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public Integer getConfidence() { return confidence; }
    public void setConfidence(Integer confidence) { this.confidence = confidence; }

    public String getCommentsToAuthors() { return commentsToAuthors; }
    public void setCommentsToAuthors(String commentsToAuthors) { this.commentsToAuthors = commentsToAuthors; }

    public String getConfidentialComments() { return confidentialComments; }
    public void setConfidentialComments(String confidentialComments) { this.confidentialComments = confidentialComments; }
}
