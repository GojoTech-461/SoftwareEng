package ma.um6p.confsub;

import ma.um6p.confsub.model.*;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Builds test objects. Entities have no setId() (the database sets the id),
 * so the tests set it with reflection.
 */
public final class TestData {

    private TestData() {
    }

    public static <T> T withId(T entity, Long id) {
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
            return entity;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    public static User user(Long id, String email) {
        String name = email.substring(0, email.indexOf('@'));
        return withId(new User(email, "hash", name, "Test", "UM6P"), id);
    }

    /** A conference in the given phase, with one topic (id 10) and deadlines in the future. */
    public static Conference conference(Long id, ConferencePhase phase) {
        Conference c = withId(new Conference("Research Day", "URD"), id);
        c.setSubmissionDeadline(LocalDateTime.now().plusDays(5));
        c.setReviewDeadline(LocalDateTime.now().plusDays(10));
        c.setNotificationDate(LocalDate.now().plusDays(15));
        c.setPhase(phase);
        c.addTopic("Machine Learning");
        withId(c.getTopics().get(0), 10L);
        return c;
    }

    /** A submission of the conference, whose corresponding author is the given user. */
    public static Submission submission(Long id, Conference conference, User author) {
        Submission s = withId(new Submission(conference), id);
        s.setTitle("A paper");
        s.setAbstractText("An abstract");
        s.setPdf("stored.pdf", "my-paper.pdf", 1234);
        s.addAuthor(author.getFullName(), author.getEmail(), author, true);
        return s;
    }
}
