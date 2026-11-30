package ma.um6p.confsub.model;

public enum ConferencePhase {
    DRAFT("Draft"),
    OPEN("Open for submission"),
    UNDER_REVIEW("Under review"),
    DECISIONS_PUBLISHED("Decisions published"),
    CLOSED("Closed");

    private final String label;

    ConferencePhase(String label){
        this.label = label;
    }

    public String getLabel(){
        return label;
    }

    public ConferencePhase next(){
        int nextIndex = ordinal() + 1;

        if(nextIndex < values().length){
            return values()[nextIndex];
        }

        return null;
    }

}


