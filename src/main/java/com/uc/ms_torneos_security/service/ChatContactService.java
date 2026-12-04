package com.uc.ms_torneos_security.service;

import com.uc.ms_torneos_security.dto.chatcontact.ChatContactResponseDTO;
import com.uc.ms_torneos_security.entity.HttpMethodType;
import com.uc.ms_torneos_security.entity.Profile;
import com.uc.ms_torneos_security.entity.Role;
import com.uc.ms_torneos_security.entity.User;
import com.uc.ms_torneos_security.exception.ApplicationException;
import com.uc.ms_torneos_security.exception.ErrorCase;
import com.uc.ms_torneos_security.repository.ProfileRepository;
import com.uc.ms_torneos_security.repository.UserRepository;
import com.uc.ms_torneos_security.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// HU-GH-01: ms_torneos_deportiva busca aquí, por correo, a quien quiere escribirle un usuario (y al
// propio usuario, para su nombre y su foto). Solo lo puede consultar quien puede iniciar un chat: así
// este endpoint no sirve para averiguar correos registrados sin tener el permiso.
@Service
@RequiredArgsConstructor
public class ChatContactService {

    // La URL y el método de "iniciar una conversación" (permiso chat · CREATE).
    private static final String START_CHAT_URL = "/api/deportiva/chat/conversations";

    private final PermissionService permissionService;

    private final UserRepository userRepository;

    private final UserRoleRepository userRoleRepository;

    private final ProfileRepository profileRepository;

    @Transactional(readOnly = true)
    public ChatContactResponseDTO findByEmail(Long callerId, String email) {
        if (!permissionService.hasPermission(callerId, HttpMethodType.POST, START_CHAT_URL)) {
            throw new ApplicationException(
                    ErrorCase.FORBIDDEN,
                    "Ninguno de tus roles tiene permiso para usar el chat"
            );
        }
        String wanted = email == null ? "" : email.trim();
        User user = userRepository.findByEmail(wanted)
                .orElseThrow(() -> new ApplicationException(
                        ErrorCase.NOT_FOUND,
                        "No hay ningún usuario registrado con el correo " + wanted
                ));
        String kind = kindOf(user.getId());
        // El nombre y la foto solo de quien se puede contactar (hincha o jugador) o de uno mismo: con el
        // correo de un administrador solo se sabe que existe y que no está disponible para chatear.
        if (kind == null && !user.getId().equals(callerId)) {
            return new ChatContactResponseDTO(user.getId(), null, user.getEmail(), user.isEnabled(), null, null);
        }
        String photo = profileRepository.findByUserId(user.getId())
                .map(Profile::getPhoto)
                .orElse(null);
        return new ChatContactResponseDTO(
                user.getId(), user.getName(), user.getEmail(), user.isEnabled(), kind, photo);
    }

    // Si tiene los dos roles, cuenta como jugador.
    private String kindOf(Long userId) {
        if (userRoleRepository.existsByUserIdAndRoleName(userId, Role.PLAYER_NAME)) {
            return "JUGADOR";
        }
        if (userRoleRepository.existsByUserIdAndRoleName(userId, Role.FAN_NAME)) {
            return "HINCHA";
        }
        return null;
    }
}
