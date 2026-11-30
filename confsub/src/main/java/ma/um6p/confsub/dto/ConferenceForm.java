package ma.um6p.confsub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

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

}
