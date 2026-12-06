package ma.um6p.confsub.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A paper submitted to a conference (FR-SUB-01 to FR-SUB-07).
 */
@Entity
@Table(name = "submissions")
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String title;

    // "abstract" is a reserved word in Java
    @Column(nullable = false, length = 3000)
    private String abstractText;

    @Column(length = 300)
    private String keywords;

    // Name of the stored file on the server disk (random, e.g. 3f2a...pdf)
    @Column(nullable = false)
    private String pdfPath;

    // Name of the file sent by the author (e.g. my-paper.pdf)
    @Column(nullable = false)
    private String pdfOriginalName;

    @Column(nullable = false)
    private long pdfSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionStatus status = SubmissionStatus.SUBMITTED;

    @Column(nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conference_id")
    private Conference conference;

    // Many-to-many: a paper has several topics, a topic is used by several papers
    @ManyToMany
    @JoinTable(name = "submission_topics",
               joinColumns = @JoinColumn(name = "submission_id"),
               inverseJoinColumns = @JoinColumn(name = "topic_id"))
    private Set<Topic> topics = new HashSet<>();

    // A Set (not a List): it is loaded together with the topics, and a List would get duplicates
    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("authorOrder ASC")
    private Set<SubmissionAuthor> authors = new LinkedHashSet<>();

    protected Submission() {
    }

    public Submission(Conference conference) {
        this.conference = conference;
    }

    @PrePersist
    void onCreate() {
        this.submittedAt = LocalDateTime.now();
        this.updatedAt = this.submittedAt;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();   // FR-SUB-05
    }

    // ----- Business methods -----

    /** FR-SUB-04: an author can edit a submission until the deadline, if it was not withdrawn. */
    public boolean isEditable() {
        return status == SubmissionStatus.SUBMITTED && conference.isOpenForSubmissions();
    }

    public void addAuthor(String fullName, String email, User user, boolean corresponding) {
        authors.add(new SubmissionAuthor(this, user, fullName, email, authors.size() + 1, corresponding));
    }

    public void setPdf(String pdfPath, String pdfOriginalName, long pdfSize) {
        this.pdfPath = pdfPath;
        this.pdfOriginalName = pdfOriginalName;
        this.pdfSize = pdfSize;
    }

    // ----- Getters and setters -----

    public Long getId() { return id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAbstractText() { return abstractText; }
    public void setAbstractText(String abstractText) { this.abstractText = abstractText; }

    public String getKeywords() { return keywords; }
    public void setKeywords(String keywords) { this.keywords = keywords; }

    public String getPdfPath() { return pdfPath; }
    public String getPdfOriginalName() { return pdfOriginalName; }
    public long getPdfSize() { return pdfSize; }

    public SubmissionStatus getStatus() { return status; }
    public void setStatus(SubmissionStatus status) { this.status = status; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public Conference getConference() { return conference; }
    public Set<Topic> getTopics() { return topics; }
    public Set<SubmissionAuthor> getAuthors() { return authors; }
}
