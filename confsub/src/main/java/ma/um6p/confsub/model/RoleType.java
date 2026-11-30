package ma.um6p.confsub.model;

public enum RoleType {
    PC_CHAIR("PC Chair"),
    REVIEWER("Reviewer"),
    AUTHOR("Author");

    private final String label;

    RoleType(String label){
        this.label = label;
    }

    public String getLabel(){
        return label;
    }
}
