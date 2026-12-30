package dev.hagsoft.apapachoapi.modules.communication.business.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/** Todos los contactos, en el orden en que deben verse en la tablet. */
public record ContactOrderRequest(@NotEmpty List<@NotNull UUID> contactIds) {
}
