package edu.sst.volunteershifthub.entity;

import jakarta.persistence.*;

import java.util.Set;
import java.util.TreeSet;

@Entity
@Table(name = "organizer_profiles")
public class OrganizerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String organizationName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 2000)
    private String mission;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "organizer_causes", joinColumns = @JoinColumn(name = "organizer_id"))
    @Column(name = "cause", nullable = false)
    private Set<String> causes = new TreeSet<>();

    protected OrganizerProfile() {
        // for JPA
    }

    public OrganizerProfile(String organizationName, String email, String mission, Set<String> causes) {
        update(organizationName, email, mission, causes);
    }

    /** Changes every editable field. The ID has no setter, so it can never be changed. */
    public void update(String organizationName, String email, String mission, Set<String> causes) {
        this.organizationName = organizationName;
        this.email = email;
        this.mission = mission;
        this.causes = new TreeSet<>(causes);
    }

    public Long getId() {
        return id;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public String getEmail() {
        return email;
    }

    public String getMission() {
        return mission;
    }

    public Set<String> getCauses() {
        return causes;
    }
}
