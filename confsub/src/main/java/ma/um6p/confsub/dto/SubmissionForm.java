package ma.um6p.confsub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import ma.um6p.confsub.model.Submission;
import ma.um6p.confsub.model.Topic;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Data of the "submit a paper" / "edit submission" form (FR-SUB-01).
 */
public class SubmissionForm {

    @NotBlank(message = "Title is required")
    @Size(max = 300, message = "Title must have at most 300 characters")
    private String title;

    @NotBlank(message = "Abstract is required")
    @Size(max = 3000, message = "Abstract must have at most 3000 characters")
    private String abstractText;

    @Size(max = 300, message = "Keywords must have at most 300 characters")
    private String keywords;

    @NotEmpty(message = "Choose at least one topic")
    private List<Long> topicIds = new ArrayList<>();

    // Co-authors, one per line: "Full Name, email@example.com"
    @Size(max = 3000, message = "Too many co-authors")
    private String coAuthorsText;

    // The PDF file. Required when submitting, optional when editing (keep the old one).
    private MultipartFile pdf;

    /** A co-author read from one line of coAuthorsText. */
    public record CoAuthor(String fullName, String email) {
    }

    /**
     * Reads coAuthorsText. Returns the list of co-authors, or throws
     * IllegalArgumentException with a clear message if a line is not "Name, email".
     */
    public List<CoAuthor> parseCoAuthors() {
        List<CoAuthor> result = new ArrayList<>();
        if (coAuthorsText == null) {
            return result;
        }
        int lineNumber = 0;
        for (String line : coAuthorsText.split("\\R")) {
            lineNumber++;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            int comma = trimmed.lastIndexOf(',');
            if (comma <= 0) {
                throw new IllegalArgumentException("Co-author line " + lineNumber + ": write \"Full name, email\".");
            }
            String name = trimmed.substring(0, comma).trim();
            String email = trimmed.substring(comma + 1).trim();
            if (name.isEmpty() || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                throw new IllegalArgumentException("Co-author line " + lineNumber + ": invalid name or email.");
            }
            result.add(new CoAuthor(name, email));
        }
        return result;
    }

    /** Pre-fills the form with an existing submission (edit page). */
    public static SubmissionForm from(Submission s) {
        SubmissionForm f = new SubmissionForm();
        f.title = s.getTitle();
        f.abstractText = s.getAbstractText();
        f.keywords = s.getKeywords();
        f.topicIds = s.getTopics().stream().map(Topic::getId).collect(Collectors.toCollection(ArrayList::new));
        f.coAuthorsText = s.getAuthors().stream()
                .filter(a -> !a.isCorresponding())
                .map(a -> a.getFullName() + ", " + a.getEmail())
                .collect(Collectors.joining("\n"));
        return f;
    }

    // ----- Getters and setters -----

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAbstractText() { return abstractText; }
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }

    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }

    public List<Long> getTopicIds() { return topicIds; }
    public void setTopicIds(List<Long> topicIds) { this.topicIds = topicIds; }

    public String getCoAuthorsText() { return coAuthorsText; }
    public void setCoAuthorsText(String coAuthorsText) { this.coAuthorsText = coAuthorsText; }

    public MultipartFile getPdf() { return pdf; }
    public void setPdf(MultipartFile pdf) { this.pdf = pdf; }

}
