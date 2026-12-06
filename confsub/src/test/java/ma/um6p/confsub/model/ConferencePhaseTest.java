package ma.um6p.confsub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** FR-CON-04: a conference only moves forward, one phase at a time. */
class ConferencePhaseTest {

    @Test
    void nextFollowsTheLifeCycle() {
        assertEquals(ConferencePhase.OPEN, ConferencePhase.DRAFT.next());
        assertEquals(ConferencePhase.UNDER_REVIEW, ConferencePhase.OPEN.next());
        assertEquals(ConferencePhase.DECISIONS_PUBLISHED, ConferencePhase.UNDER_REVIEW.next());
        assertEquals(ConferencePhase.CLOSED, ConferencePhase.DECISIONS_PUBLISHED.next());
    }

    @Test
    void closedHasNoNextPhase() {
        assertNull(ConferencePhase.CLOSED.next());
    }
}
