package dev.hagsoft.apapachoapi.modules.communication.business.dto;

import dev.hagsoft.apapachoapi.modules.communication.data.VideoChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * El id lo genera quien crea el contacto (UUID). Si la red falla y la app reintenta con el mismo id,
 * no se duplica.
 */
public record CreateContactRequest(
        @NotNull UUID id,

        @NotBlank @Size(max = 120) String name,

        @NotNull @Pattern(regexp = ContactFormats.PHONE, message = ContactFormats.PHONE_MESSAGE)
        String phone,

        @NotNull VideoChannel videoChannel,

        @Size(max = 200) @Pattern(regexp = ContactFormats.MEET_URL, message = ContactFormats.MEET_URL_MESSAGE)
        String meetUrl
) {
}
