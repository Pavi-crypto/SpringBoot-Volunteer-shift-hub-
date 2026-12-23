package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class VolunteerShiftService {

    private final VolunteerShiftRepository shifts;
    private final OrganizerProfileRepository organizers;

    public VolunteerShiftService(VolunteerShiftRepository shifts, OrganizerProfileRepository organizers) {
        this.shifts = shifts;
        this.organizers = organizers;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        VolunteerShift shift = new VolunteerShift(
                request.title().strip(),
                request.description().strip(),
                Tags.normalize(request.causeTags()),
                loadOwner(request.ownerId()));
        return toResponse(shifts.save(shift));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findAll() {
        return shifts.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        return toResponse(load(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = load(id);
        shift.update(
                request.title().strip(),
                request.description().strip(),
                Tags.normalize(request.causeTags()),
                loadOwner(request.ownerId()));
        return toResponse(shifts.save(shift));
    }

    /** Takes each value from the request, or from the stored record when the request has null. */
    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = load(id);
        String title = Optional.ofNullable(request.title()).map(String::strip).orElse(shift.getTitle());
        String description = Optional.ofNullable(request.description()).map(String::strip)
                .orElse(shift.getDescription());
        Set<String> causeTags = Optional.ofNullable(request.causeTags()).map(Tags::normalize)
                .orElse(shift.getCauseTags());
        OrganizerProfile owner = request.ownerId() == null ? shift.getOwner() : loadOwner(request.ownerId());

        shift.update(title, description, causeTags, owner);
        return toResponse(shifts.save(shift));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> searchByTag(String tag) {
        return shifts.findDistinctByTag(Tags.searchTerm(tag)).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        loadOwner(ownerId); // 404 for an unknown organizer instead of an empty list
        return shifts.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private VolunteerShift load(Long id) {
        return shifts.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No volunteer shift with ID " + id));
    }

    private OrganizerProfile loadOwner(Long ownerId) {
        return organizers.findById(ownerId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No organizer profile with ID " + ownerId));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                shift.getCauseTags().stream().sorted().toList(),
                shift.getOwner().getId());
    }
}
