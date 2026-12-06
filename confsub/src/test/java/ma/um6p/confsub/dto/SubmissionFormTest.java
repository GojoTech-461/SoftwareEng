package ma.um6p.confsub.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FR-SUB-03: co-authors are given as "Full name, email", one per line. */
class SubmissionFormTest {

    @Test
    void coAuthorsAreParsedLineByLine() {
        SubmissionForm f = new SubmissionForm();
        f.setCoAuthorsText("Ahmed Benali, ahmed@um6p.ma\n\n  Sara El Idrissi , sara@example.org  ");

        List<SubmissionForm.CoAuthor> coAuthors = f.parseCoAuthors();

        assertEquals(2, coAuthors.size());
        assertEquals("Ahmed Benali", coAuthors.get(0).fullName());
        assertEquals("sara@example.org", coAuthors.get(1).email());
    }

    @Test
    void emptyTextMeansNoCoAuthor() {
        assertTrue(new SubmissionForm().parseCoAuthors().isEmpty());
    }

    @Test
    void lineWithoutCommaIsRefused() {
        SubmissionForm f = new SubmissionForm();
        f.setCoAuthorsText("Ahmed Benali ahmed@um6p.ma");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, f::parseCoAuthors);
        assertTrue(e.getMessage().contains("line 1"));
    }

    @Test
    void invalidEmailIsRefused() {
        SubmissionForm f = new SubmissionForm();
        f.setCoAuthorsText("Ahmed Benali, not-an-email");
        assertThrows(IllegalArgumentException.class, f::parseCoAuthors);
    }
}
