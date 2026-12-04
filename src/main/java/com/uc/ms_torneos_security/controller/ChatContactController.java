package com.uc.ms_torneos_security.controller;

import com.uc.ms_torneos_security.dto.chatcontact.ChatContactResponseDTO;
import com.uc.ms_torneos_security.service.ChatContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Interno (HU-GH-01): ms_torneos_deportiva reenvía el JWT del usuario y pregunta por un contacto del
// chat: GET /api/internal/security/chat-contacts?email=juan@correo.com. 404 si el correo no está
// registrado; 403 si quien pregunta no puede iniciar chats.
@RestController
@RequestMapping("/api/internal/security/chat-contacts")
@RequiredArgsConstructor
public class ChatContactController {

    private final ChatContactService chatContactService;

    @GetMapping
    public ChatContactResponseDTO findByEmail(@AuthenticationPrincipal Jwt jwt,
                                              @RequestParam(defaultValue = "") String email) {
        return chatContactService.findByEmail(Long.valueOf(jwt.getSubject()), email);
    }
}
