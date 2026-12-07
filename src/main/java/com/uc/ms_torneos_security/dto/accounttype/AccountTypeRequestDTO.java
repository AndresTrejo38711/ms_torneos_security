package com.uc.ms_torneos_security.dto.accounttype;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// Cuerpo de POST /api/auth/me/account-types: { "type": "HINCHA" } o { "type": "JUGADOR" }.
@Getter
@Setter
public class AccountTypeRequestDTO {

    @NotNull(
            message = "El tipo de perfil es obligatorio (HINCHA o JUGADOR)"
    )
    private AccountType type;
}
