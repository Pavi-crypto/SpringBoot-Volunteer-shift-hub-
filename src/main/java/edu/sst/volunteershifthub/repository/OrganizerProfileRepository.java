package edu.sst.volunteershifthub.repository;

import edu.sst.volunteershifthub.entity.OrganizerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrganizerProfileRepository extends JpaRepository<OrganizerProfile, Long> {

    Optional<OrganizerProfile> findByEmailIgnoreCase(String email);

    @Query("select distinct o from OrganizerProfile o join o.causes c where lower(c) = lower(:tag) order by o.id")
    List<OrganizerProfile> findDistinctByTag(@Param("tag") String tag);
}
