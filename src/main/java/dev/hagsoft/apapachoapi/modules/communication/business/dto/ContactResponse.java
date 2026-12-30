package dev.hagsoft.apapachoapi.modules.communication.business.dto;

import dev.hagsoft.apapachoapi.modules.communication.data.VideoChannel;

import java.util.UUID;

/** photoKey es null si no hay foto; si cambia, la app debe volver a descargarla. */
public record ContactResponse(
        UUID id,
        String name,
        String phone,
        VideoChannel videoChannel,
        String meetUrl,
        String photoKey,
        int sortOrder
) {
}
