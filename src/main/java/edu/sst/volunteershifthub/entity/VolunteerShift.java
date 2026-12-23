package edu.sst.volunteershifthub.entity;

import jakarta.persistence.*;

import java.util.Set;
import java.util.TreeSet;

@Entity
@Table(name = "volunteer_shifts")
public class VolunteerShift {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    /** What volunteers will do, and when and where they meet. */
    @Column(nullable = false, length = 2000)
    private String description;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "shift_cause_tags", joinColumns = @JoinColumn(name = "shift_id"))
    @Column(name = "tag", nullable = false)
    private Set<String> causeTags = new TreeSet<>();

    /** Many shifts belong to one organizer. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private OrganizerProfile owner;

    protected VolunteerShift() {
        // for JPA
    }

    public VolunteerShift(String title, String description, Set<String> causeTags, OrganizerProfile owner) {
        update(title, description, causeTags, owner);
    }

    /** Changes every editable field. The ID has no setter, so it can never be changed. */
    public void update(String title, String description, Set<String> causeTags, OrganizerProfile owner) {
        this.title = title;
        this.description = description;
        this.causeTags = new TreeSet<>(causeTags);
        this.owner = owner;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Set<String> getCauseTags() {
        return causeTags;
    }

    public OrganizerProfile getOwner() {
        return owner;
    }
}
