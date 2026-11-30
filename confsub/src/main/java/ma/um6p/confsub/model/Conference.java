package ma.um6p.confsub.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "conferences")
public class Conference {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 30)
    private String acronym;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private LocalDateTime submissionDeadline;

    @Column(nullable = false)
    private LocalDateTime reviewDeadline;

    @Column(nullable = false)
    private LocalDate notificationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ConferencePhase phase = ConferencePhase.DRAFT;

    @OneToMany(mappedBy = "conference", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("name ASC")
    private List<Topic> topics = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate(){
        this.createdAt = LocalDateTime.now();
    }

    protected Conference(){
    }

    public Conference(String name, String acronym) {
        this.name = name;
        this.acronym = acronym;
    }

    public boolean isOpenForSubmissions(){
        return phase == ConferencePhase.OPEN && LocalDateTime.now().isBefore(submissionDeadline);
    }

    public boolean isEditable() {
        return phase == ConferencePhase.DRAFT || phase == ConferencePhase.OPEN;
    }

    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAcronym() { return acronym; }
    public void setAcronym(String acronym) { this.acronym = acronym; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getSubmissionDeadline() { return submissionDeadline; }
    public void setSubmissionDeadline(LocalDateTime submissionDeadline) { this.submissionDeadline = submissionDeadline; }

    public LocalDateTime getReviewDeadline() { return reviewDeadline; }
    public void setReviewDeadline(LocalDateTime reviewDeadline) { this.reviewDeadline = reviewDeadline; }

    public LocalDate getNotificationDate() { return notificationDate; }
    public void setNotificationDate(LocalDate notificationDate) { this.notificationDate = notificationDate; }

    public ConferencePhase getPhase() { return phase; }
    public void setPhase(ConferencePhase phase) { this.phase = phase; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public void addTopic(String topicName){
        topics.add(new Topic(topicName, this));
    }

    public List<Topic> getTopics() {
        return topics;
    }

}

