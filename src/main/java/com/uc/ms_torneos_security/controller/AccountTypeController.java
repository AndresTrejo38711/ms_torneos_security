package com.uc.ms_torneos_security.controller;

import com.uc.ms_torneos_security.dto.accounttype.AccountTypeRequestDTO;
import com.uc.ms_torneos_security.dto.auth.MeResponseDTO;
import com.uc.ms_torneos_security.service.AccountTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// "Completa tu perfil": quien ya tiene cuenta elige si es hincha, jugador o las dos cosas (una petición
// por cada tipo). Solo pide sesión, no un permiso: una cuenta recién creada todavía no tiene ningún rol.
@RestController
@RequestMapping("/api/auth/me/account-types")
@RequiredArgsConstructor
public class AccountTypeController {

    private final AccountTypeService accountTypeService;

    // { "type": "HINCHA" } o { "type": "JUGADOR" }. Responde como /api/auth/me, con los roles nuevos.
    @PostMapping
    public MeResponseDTO choose(@AuthenticationPrincipal Jwt jwt,
                                @Valid @RequestBody AccountTypeRequestDTO dto) {
        return accountTypeService.choose(Long.valueOf(jwt.getSubject()), dto.getType());
    }
}
