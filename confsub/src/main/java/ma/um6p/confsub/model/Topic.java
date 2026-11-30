package ma.um6p.confsub.model;

import jakarta.persistence.*;

@Entity
@Table(name = "topics")
public class Topic {

    @Id
    @GeneratedValue( strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conference_id")
    private Conference conference;

    protected Topic(){
    }

    public Topic(String name, Conference conference){
        this.name = name;
        this.conference = conference;
    }

    public Long getId(){
        return id;
    }

    public String getName(){
        return name;
    }

    public Conference getConference(){
        return conference;
    }

    public void setName(String name){
        this.name = name;
    }
}

