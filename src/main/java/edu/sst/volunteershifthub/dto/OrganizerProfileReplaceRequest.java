package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

/** PUT body: the full editable state, so every field is required. */
public record OrganizerProfileReplaceRequest(
        @NotBlank @Size(max = 255) String organizationName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 2000) String mission,
        @NotEmpty Set<@NotBlank @Size(max = 255) String> causes
) {
}
