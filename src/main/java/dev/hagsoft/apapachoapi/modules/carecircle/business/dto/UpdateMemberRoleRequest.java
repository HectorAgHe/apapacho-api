package dev.hagsoft.apapachoapi.modules.carecircle.business.dto;

import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(@NotNull CareRole role) {
}
