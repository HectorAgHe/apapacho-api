package dev.hagsoft.apapachoapi.modules.carecircle.business.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos para crear o editar a un adulto mayor. */
public record SaveCareRecipientRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 64) String timeZone,
        @Size(max = 300) String referenceAddress
) {
}
