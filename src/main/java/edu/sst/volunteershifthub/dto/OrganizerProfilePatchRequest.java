package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** PATCH body: every field is optional. A null field is left unchanged. */
public record OrganizerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 255) String organizationName,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Email @Size(max = 255) String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") @Size(max = 2000) String mission,
        @Size(min = 1) Set<@NotBlank @Size(max = 255) String> causes
) {
}
