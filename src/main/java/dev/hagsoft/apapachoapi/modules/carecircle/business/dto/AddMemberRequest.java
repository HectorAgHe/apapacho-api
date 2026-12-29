package dev.hagsoft.apapachoapi.modules.carecircle.business.dto;

import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Agrega al círculo a alguien que ya tiene cuenta. */
public record AddMemberRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull CareRole role
) {
}
