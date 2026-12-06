package ma.um6p.confsub.model;

/**
 * Decision of the PC chair on a submission (FR-DEC-02).
 */
public enum DecisionOutcome {
    ACCEPT("Accept"),
    REJECT("Reject");

    private final String label;

    DecisionOutcome(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
