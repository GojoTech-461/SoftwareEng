package ma.um6p.confsub.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "conference_roles", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "conference_id", "role"}))
public class ConferenceRole {

    @Id
    @GeneratedValue( strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne( fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conference_id")
    private Conference conference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoleType role;

    @Column(nullable = false, updatable = false)
    private LocalDateTime grantedAt;

    @PrePersist
    void onCreate(){
        grantedAt = LocalDateTime.now();
    }

    protected ConferenceRole(){
    }

    public ConferenceRole(User user, Conference conference, RoleType role){
        this.user =  user;
        this.conference = conference;
        this.role = role;
    }

    public Long getId(){
        return id;
    }

    public User getUser(){
        return user;
    }

    public Conference getConference(){
        return conference;
    }

    public RoleType getRole(){
        return role;
    }

    public LocalDateTime getGrantedAt(){
        return grantedAt;
    }


}
