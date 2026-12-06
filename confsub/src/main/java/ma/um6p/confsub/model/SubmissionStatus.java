package ma.um6p.confsub.model;

/**
 * Life cycle of a submission (SRS, Appendix B).
 */
public enum SubmissionStatus {
    SUBMITTED("Submitted"),
    WITHDRAWN("Withdrawn"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected");

    private final String label;

    SubmissionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
