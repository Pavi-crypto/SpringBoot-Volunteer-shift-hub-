package edu.sst.volunteershifthub;

import com.jayway.jsonpath.JsonPath;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class VolunteerShiftHubApiTest {

    private static final String RIVER_TEAM = """
            {"organizationName": "River Cleanup Collective", "email": "river-team@example.test",
             "mission": "Organizes riverside cleanups", "causes": ["environment"]}""";
    private static final String FOOD_BANK = """
            {"organizationName": "City Food Bank", "email": "food@example.test",
             "mission": "Shares food", "causes": ["food", "community"]}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private OrganizerProfileRepository organizers;
    @Autowired
    private VolunteerShiftRepository shifts;

    private int river;
    private int sorting;

    /** Every test starts with the sample organizer and shift from the lab sheet. */
    @BeforeEach
    void loadSample() throws Exception {
        shifts.deleteAll();
        organizers.deleteAll();
        river = createdId("/api/profiles", RIVER_TEAM);
        sorting = createdId("/api/listings", shiftJson("Riverside sorting shift", river));
    }

    @Test
    void sampleCanBeFoundByTagAndByOwner() throws Exception {
        mvc.perform(get("/api/profiles/search?tag=environment"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains(river)));
        mvc.perform(get("/api/listings/search?tag=cleanup"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains(sorting)));
        mvc.perform(get("/api/listings/by-owner/" + river))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains(sorting)));
    }

    @Test
    void responsesHaveOnlyTheDtoFields() throws Exception {
        mvc.perform(get("/api/profiles/" + river)).andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()",
                        containsInAnyOrder("id", "organizationName", "email", "mission", "causes")));
        mvc.perform(get("/api/listings/" + sorting)).andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()",
                        containsInAnyOrder("id", "title", "description", "causeTags", "ownerId")));
    }

    @Test
    void listsReturnEveryRecord() throws Exception {
        int food = createdId("/api/profiles", FOOD_BANK);
        mvc.perform(get("/api/profiles")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(river, food)));
        mvc.perform(get("/api/listings")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(sorting)));
    }

    @Test
    void searchIgnoresCaseButNeedsTheWholeTag() throws Exception {
        mvc.perform(get("/api/profiles/search?tag=EnViRoNmEnT")).andExpect(jsonPath("$[*].id", contains(river)));
        mvc.perform(get("/api/listings/search?tag=CLEANUP")).andExpect(jsonPath("$[*].id", contains(sorting)));
        mvc.perform(get("/api/profiles/search?tag=environ")).andExpect(jsonPath("$", empty()));
        mvc.perform(get("/api/listings/search?tag=clean")).andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void tagsThatDifferOnlyByCaseAreStoredOnce() throws Exception {
        json(patch("/api/listings/" + sorting), """
                {"causeTags": ["Cleanup", "cleanup", " RIVER "]}""")
                .andExpect(status().isOk()).andExpect(jsonPath("$.causeTags", contains("cleanup", "river")));
        mvc.perform(get("/api/listings/search?tag=cleanup")).andExpect(jsonPath("$[*].id", contains(sorting)));
    }

    @Test
    void putReplacesAllFieldsAndKeepsTheId() throws Exception {
        json(put("/api/profiles/" + river), """
                {"id": 5000, "organizationName": "River Team", "email": "new@example.test",
                 "mission": "New mission", "causes": ["water"]}""")
                .andExpect(status().isOk());
        mvc.perform(get("/api/profiles/" + river))
                .andExpect(jsonPath("$.organizationName").value("River Team"))
                .andExpect(jsonPath("$.email").value("new@example.test"))
                .andExpect(jsonPath("$.mission").value("New mission"))
                .andExpect(jsonPath("$.causes", contains("water")));

        int food = createdId("/api/profiles", FOOD_BANK);
        json(put("/api/listings/" + sorting), """
                {"title": "Packing", "description": "Sunday 10:00", "causeTags": ["food"], "ownerId": %d}"""
                .formatted(food)).andExpect(status().isOk());
        mvc.perform(get("/api/listings/" + sorting))
                .andExpect(jsonPath("$.title").value("Packing"))
                .andExpect(jsonPath("$.description").value("Sunday 10:00"))
                .andExpect(jsonPath("$.causeTags", contains("food")))
                .andExpect(jsonPath("$.ownerId").value(food));
    }

    @Test
    void putWithMissingFieldsIsRejected() throws Exception {
        json(put("/api/profiles/" + river), "{\"mission\": \"Only this\"}").andExpect(status().isBadRequest());
        json(put("/api/listings/" + sorting), "{\"title\": \"Only this\"}").andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOneFieldAndIgnoresNull() throws Exception {
        json(patch("/api/profiles/" + river), "{\"mission\": \"Cleaner rivers\", \"email\": null}")
                .andExpect(status().isOk());
        mvc.perform(get("/api/profiles/" + river))
                .andExpect(jsonPath("$.mission").value("Cleaner rivers"))
                .andExpect(jsonPath("$.organizationName").value("River Cleanup Collective"))
                .andExpect(jsonPath("$.email").value("river-team@example.test"))
                .andExpect(jsonPath("$.causes", contains("environment")));

        json(patch("/api/listings/" + sorting), "{\"title\": \"Evening shift\", \"ownerId\": null}")
                .andExpect(status().isOk());
        mvc.perform(get("/api/listings/" + sorting))
                .andExpect(jsonPath("$.title").value("Evening shift"))
                .andExpect(jsonPath("$.description").value("Saturday 09:00 at the east entrance"))
                .andExpect(jsonPath("$.causeTags", contains("cleanup")))
                .andExpect(jsonPath("$.ownerId").value(river));
    }

    @Test
    void anEmailCanBelongToOnlyOneProfile() throws Exception {
        int food = createdId("/api/profiles", FOOD_BANK);
        json(post("/api/profiles"), RIVER_TEAM.replace("river-team", "RIVER-Team")).andExpect(status().isConflict());
        json(put("/api/profiles/" + food), RIVER_TEAM).andExpect(status().isConflict());
        json(patch("/api/profiles/" + food), "{\"email\": \"River-Team@example.test\"}")
                .andExpect(status().isConflict());
        // Keeping its own email is not a conflict.
        json(put("/api/profiles/" + river), RIVER_TEAM).andExpect(status().isOk());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        for (String body : new String[] {"{}", "{broken", RIVER_TEAM.replace("river-team@example.test", "nope"),
                RIVER_TEAM.replace("River Cleanup Collective", "  "), RIVER_TEAM.replace("\"environment\"", ""),
                RIVER_TEAM.replace("environment", " ")}) {
            json(post("/api/profiles"), body).andExpect(status().isBadRequest());
        }
        for (String body : new String[] {"{}", "{\"title\": \"No owner\", \"description\": \"d\", \"causeTags\": [\"t\"]}"}) {
            json(post("/api/listings"), body).andExpect(status().isBadRequest());
        }
        for (String body : new String[] {"{\"title\": \" \"}", "{\"causeTags\": []}", "{\"ownerId\": \"x\"}"}) {
            json(patch("/api/listings/" + sorting), body).andExpect(status().isBadRequest());
        }
        json(patch("/api/profiles/" + river), "{\"email\": \"nope\"}").andExpect(status().isBadRequest());
        for (String path : new String[] {"/api/profiles/abc", "/api/listings/abc", "/api/profiles/search",
                "/api/listings/search", "/api/profiles/search?tag=", "/api/listings/search?tag=%20"}) {
            mvc.perform(get(java.net.URI.create(path))).andExpect(status().isBadRequest());
        }
    }

    @Test
    void unknownRecordsAreNotFound() throws Exception {
        for (String path : new String[] {"/api/profiles/999999", "/api/listings/999999",
                "/api/listings/by-owner/999999"}) {
            mvc.perform(get(path)).andExpect(status().isNotFound());
        }
        json(put("/api/profiles/999999"), FOOD_BANK).andExpect(status().isNotFound());
        json(patch("/api/profiles/999999"), "{}").andExpect(status().isNotFound());
        json(put("/api/listings/999999"), shiftJson("x", river)).andExpect(status().isNotFound());
        json(patch("/api/listings/999999"), "{}").andExpect(status().isNotFound());
    }

    @Test
    void aShiftNeedsAnExistingOwner() throws Exception {
        json(post("/api/listings"), shiftJson("x", 999999)).andExpect(status().isNotFound());
        json(put("/api/listings/" + sorting), shiftJson("x", 999999)).andExpect(status().isNotFound());
        json(patch("/api/listings/" + sorting), "{\"ownerId\": 999999}").andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/" + sorting)).andExpect(jsonPath("$.ownerId").value(river));
    }

    @Test
    void ownerWithoutShiftsReturnsAnEmptyList() throws Exception {
        int food = createdId("/api/profiles", FOOD_BANK);
        mvc.perform(get("/api/listings/by-owner/" + food)).andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    private ResultActions json(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int createdId(String path, String body) throws Exception {
        String response = json(post(path), body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private static String shiftJson(String title, int ownerId) {
        return """
                {"title": "%s", "description": "Saturday 09:00 at the east entrance",
                 "causeTags": ["cleanup"], "ownerId": %d}""".formatted(title, ownerId);
    }
}
