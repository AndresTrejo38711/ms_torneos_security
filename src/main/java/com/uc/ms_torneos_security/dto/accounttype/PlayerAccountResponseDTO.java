package com.uc.ms_torneos_security.dto.accounttype;

import java.util.List;

// Cómo quedó la cuenta después de aprobarla como jugador: sus roles ya incluyen "Jugador" y ya no
// "Aspirante a jugador".
public record PlayerAccountResponseDTO(
        Long userId,
        String email,
        List<String> roles) {
}
