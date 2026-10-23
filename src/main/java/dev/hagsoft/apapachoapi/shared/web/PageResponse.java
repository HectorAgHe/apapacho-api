package dev.hagsoft.apapachoapi.shared.web;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Respuesta paginada propia. No devolvemos el {@link Page} de Spring directamente porque su JSON
 * trae muchos campos internos y puede cambiar entre versiones; este contrato lo controlamos nosotros.
 *
 * <p>Uso en un servicio: {@code PageResponse.from(repository.findAll(pageable).map(Mapper::toResponse))}</p>
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
