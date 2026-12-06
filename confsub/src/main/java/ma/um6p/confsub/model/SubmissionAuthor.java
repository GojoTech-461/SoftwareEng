package ma.um6p.confsub.model;

import jakarta.persistence.*;

/**
 * An author of a submission, in order (class "SubmissionAuthor" of the class diagram).
 * A co-author does not need an account: "user" is null in that case.
 */
@Entity
@Table(name = "submission_authors")
public class SubmissionAuthor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id")
    private Submission submission;

    // Optional link: only if the co-author has an account with the same email
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private int authorOrder;

    // true for the author who submitted the paper
    @Column(nullable = false)
    private boolean corresponding;

    protected SubmissionAuthor() {
    }

    public SubmissionAuthor(Submission submission, User user, String fullName, String email,
                            int authorOrder, boolean corresponding) {
        this.submission = submission;
        this.user = user;
        this.fullName = fullName;
        this.email = email;
        this.authorOrder = authorOrder;
        this.corresponding = corresponding;
    }

    public Long getId() { return id; }
    public Submission getSubmission() { return submission; }
    public User getUser() { return user; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public int getAuthorOrder() { return authorOrder; }
    public boolean isCorresponding() { return corresponding; }
}
