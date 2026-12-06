package ma.um6p.confsub.model;

import ma.um6p.confsub.TestData;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FR-CON-08 and editability rules of a conference. */
class ConferenceTest {

    @Test
    void openForSubmissionsOnlyWhenOpenAndBeforeDeadline() {
        Conference c = TestData.conference(1L, ConferencePhase.OPEN);
        assertTrue(c.isOpenForSubmissions());

        c.setSubmissionDeadline(LocalDateTime.now().minusMinutes(1));
        assertFalse(c.isOpenForSubmissions(), "deadline passed, even if the phase is still OPEN");
    }

    @Test
    void notOpenForSubmissionsInDraft() {
        assertFalse(TestData.conference(1L, ConferencePhase.DRAFT).isOpenForSubmissions());
    }

    @Test
    void editableOnlyBeforeTheReview() {
        assertTrue(TestData.conference(1L, ConferencePhase.DRAFT).isEditable());
        assertTrue(TestData.conference(1L, ConferencePhase.OPEN).isEditable());
        assertFalse(TestData.conference(1L, ConferencePhase.UNDER_REVIEW).isEditable());
    }
}
