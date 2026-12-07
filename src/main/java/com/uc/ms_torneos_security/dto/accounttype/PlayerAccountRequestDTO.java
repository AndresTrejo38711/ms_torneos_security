package com.uc.ms_torneos_security.dto.accounttype;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// Cuerpo de POST /api/internal/security/player-accounts: { "userId": 12 }, el usuario cuya solicitud de
// jugador se acaba de aprobar en ms_torneos_deportiva.
@Getter
@Setter
public class PlayerAccountRequestDTO {

    @NotNull(
            message = "El id del usuario es obligatorio"
    )
    private Long userId;
}
