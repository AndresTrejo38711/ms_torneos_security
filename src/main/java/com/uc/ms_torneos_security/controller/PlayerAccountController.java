package com.uc.ms_torneos_security.controller;

import com.uc.ms_torneos_security.dto.accounttype.PlayerAccountRequestDTO;
import com.uc.ms_torneos_security.dto.accounttype.PlayerAccountResponseDTO;
import com.uc.ms_torneos_security.service.AccountTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Interno: ms_torneos_deportiva reenvía el JWT del administrador que aprueba una solicitud de jugador y
// pide que esa cuenta pase a ser jugador: POST /api/internal/security/player-accounts { "userId": 12 }.
// 403 si quien lo pide no puede aprobar solicitudes; 404 si la cuenta ya no existe.
@RestController
@RequestMapping("/api/internal/security/player-accounts")
@RequiredArgsConstructor
public class PlayerAccountController {

    private final AccountTypeService accountTypeService;

    @PostMapping
    public PlayerAccountResponseDTO approve(@AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody PlayerAccountRequestDTO dto) {
        return accountTypeService.approvePlayer(Long.valueOf(jwt.getSubject()), dto.getUserId());
    }
}
