package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class OrganizerProfileService {

    private final OrganizerProfileRepository organizers;

    public OrganizerProfileService(OrganizerProfileRepository organizers) {
        this.organizers = organizers;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String email = checkEmail(request.email(), null);
        OrganizerProfile organizer = new OrganizerProfile(
                request.organizationName().strip(),
                email,
                request.mission().strip(),
                Tags.normalize(request.causes()));
        return store(organizer);
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {
        return organizers.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return toResponse(load(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile organizer = load(id);
        organizer.update(
                request.organizationName().strip(),
                checkEmail(request.email(), id),
                request.mission().strip(),
                Tags.normalize(request.causes()));
        return store(organizer);
    }

    /** Takes each value from the request, or from the stored record when the request has null. */
    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile organizer = load(id);
        String name = Optional.ofNullable(request.organizationName()).map(String::strip)
                .orElse(organizer.getOrganizationName());
        String email = request.email() == null ? organizer.getEmail() : checkEmail(request.email(), id);
        String mission = Optional.ofNullable(request.mission()).map(String::strip)
                .orElse(organizer.getMission());
        Set<String> causes = Optional.ofNullable(request.causes()).map(Tags::normalize)
                .orElse(organizer.getCauses());

        organizer.update(name, email, mission, causes);
        return store(organizer);
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {
        return organizers.findDistinctByTag(Tags.searchTerm(tag)).stream().map(this::toResponse).toList();
    }

    private OrganizerProfile load(Long id) {
        return organizers.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No organizer profile with ID " + id));
    }

    /** Returns the email in lower case, or fails with 409 if a different profile already uses it. */
    private String checkEmail(String rawEmail, Long ownId) {
        String email = rawEmail.strip().toLowerCase(Locale.ROOT);
        Optional<OrganizerProfile> existing = organizers.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().getId().equals(ownId)) {
            throw emailTaken();
        }
        return email;
    }

    /** If two requests pass checkEmail together, the unique column still rejects the second one. */
    private OrganizerProfileResponse store(OrganizerProfile organizer) {
        try {
            return toResponse(organizers.saveAndFlush(organizer));
        } catch (DataIntegrityViolationException e) {
            throw emailTaken();
        }
    }

    private ResponseStatusException emailTaken() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "This contact email is already in use");
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile organizer) {
        return new OrganizerProfileResponse(
                organizer.getId(),
                organizer.getOrganizationName(),
                organizer.getEmail(),
                organizer.getMission(),
                organizer.getCauses().stream().sorted().toList());
    }
}
