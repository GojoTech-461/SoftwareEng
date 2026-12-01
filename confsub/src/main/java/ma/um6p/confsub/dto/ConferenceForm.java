package ma.um6p.confsub.dto;
import ma.um6p.confsub.model.Conference;
import ma.um6p.confsub.model.Topic;
import java.util.stream.Collectors;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ConferenceForm {

    @NotBlank(message = "Name is required")
    @Size(max = 200, message = "Name is too long")
    private String name;

    @NotBlank(message = "Acronym is required")
    @Size(max = 30, message = "Acronym must have at most 30 characters")
    private String acronym;

    @Size(max = 2000, message = "The description must have at most 2000 characters")
    private String description;

    @NotNull(message = "Submission deadline is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime submissionDeadline;

    @NotNull(message = "Review Deadline is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime reviewDeadline;

    @NotNull(message = "Notification date is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate notificationDate;

    @NotBlank(message = "The topics are required")
    private String topicsText;

    public List<String> topicNames(){
        if(topicsText == null){
            return List.of();
        }
        return Arrays.stream(topicsText.split("\\R")).map(String::trim).filter(s -> !s.isEmpty()).distinct().toList();
    }

    public boolean datesInOrder(){
        if(submissionDeadline == null || reviewDeadline == null || notificationDate == null){
            return true;
        }
        return submissionDeadline.isBefore(reviewDeadline) && reviewDeadline.toLocalDate().isBefore(notificationDate) ;
    }

    public static ConferenceForm from(Conference c){
        ConferenceForm f  = new ConferenceForm();
        f.name = c.getName();
        f.acronym = c.getAcronym();
        f.description = c.getDescription();
        f.submissionDeadline = c.getSubmissionDeadline();
        f.reviewDeadline = c.getReviewDeadline();
        f.notificationDate = c.getNotificationDate();

        f.topicsText = c.getTopics().stream().map(Topic::getName).collect(Collectors.joining("\n"));

        return f;
    }

        // ----- Getters and setters -----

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

    public String getTopicsText() { return topicsText; }
    public void setTopicsText(String topicsText) { this.topicsText = topicsText; }

}
