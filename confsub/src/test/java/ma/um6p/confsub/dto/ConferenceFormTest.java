package ma.um6p.confsub.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FR-CON-02, FR-CON-03 */
class ConferenceFormTest {

    private ConferenceForm form(String submission, String review, String notification) {
        ConferenceForm f = new ConferenceForm();
        f.setSubmissionDeadline(LocalDateTime.parse(submission));
        f.setReviewDeadline(LocalDateTime.parse(review));
        f.setNotificationDate(LocalDate.parse(notification));
        return f;
    }

    @Test
    void datesInTheRightOrderAreAccepted() {
        assertTrue(form("2026-12-10T23:59", "2026-12-15T23:59", "2026-12-20").datesInOrder());
    }

    @Test
    void reviewDeadlineBeforeSubmissionDeadlineIsRefused() {
        assertFalse(form("2026-12-15T23:59", "2026-12-10T23:59", "2026-12-20").datesInOrder());
    }

    @Test
    void reviewDeadlineAfterNotificationIsRefused() {
        assertFalse(form("2026-12-10T23:59", "2026-12-21T12:00", "2026-12-20").datesInOrder());
    }

    @Test
    void missingDatesAreLeftToNotNullValidation() {
        assertTrue(new ConferenceForm().datesInOrder());
    }

    @Test
    void topicNamesAreTrimmedWithoutBlankLinesOrDuplicates() {
        ConferenceForm f = new ConferenceForm();
        f.setTopicsText("  Machine Learning \n\nSecurity\r\nMachine Learning\n   ");
        assertEquals(List.of("Machine Learning", "Security"), f.topicNames());
    }
}
