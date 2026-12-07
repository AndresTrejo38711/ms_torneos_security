package com.uc.ms_torneos_security.service;

import com.uc.ms_torneos_security.dto.accounttype.AccountType;
import com.uc.ms_torneos_security.dto.accounttype.PlayerAccountResponseDTO;
import com.uc.ms_torneos_security.dto.auth.MeResponseDTO;
import com.uc.ms_torneos_security.entity.HttpMethodType;
import com.uc.ms_torneos_security.entity.Role;
import com.uc.ms_torneos_security.entity.User;
import com.uc.ms_torneos_security.entity.UserRole;
import com.uc.ms_torneos_security.exception.ApplicationException;
import com.uc.ms_torneos_security.exception.ErrorCase;
import com.uc.ms_torneos_security.repository.RoleRepository;
import com.uc.ms_torneos_security.repository.UserRepository;
import com.uc.ms_torneos_security.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Herencia Usuario → Hincha / Jugador. El usuario (el padre) vive aquí; sus datos de hincha y de jugador
// (las hijas: tablas fans y players) viven en ms_torneos_deportiva, cada una con el id de este usuario.
// Aquí solo se decide qué puede hacer cada tipo, con roles:
// - hincha: recibe el rol Aficionado al elegirlo, sin esperar a nadie;
// - jugador: recibe "Aspirante a jugador", que solo deja enviar su solicitud. Cuando un administrador
//   la aprueba en ms_torneos_deportiva, ese rol se cambia por "Jugador".
// Una persona puede ser las dos cosas a la vez.
@Service
@RequiredArgsConstructor
public class AccountTypeService {

    // "Aprobar una solicitud de jugador" en ms_torneos_deportiva (permiso solicitudes-jugador · UPDATE).
    private static final String APPROVE_REQUEST_URL = "/api/deportiva/player-requests/0/approve";

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    private final UserRoleRepository userRoleRepository;

    private final PermissionService permissionService;

    private final AuthService authService;

    // El usuario de la sesión elige ser hincha o jugador. Repetirlo no cambia nada. Devuelve lo mismo
    // que /api/auth/me, ya con el rol nuevo y sus permisos.
    @Transactional
    public MeResponseDTO choose(Long userId, AccountType type) {
        User user = findUser(userId);
        if (type == AccountType.HINCHA) {
            grant(user, Role.FAN_NAME);
        } else if (!userRoleRepository.existsByUserIdAndRoleName(userId, Role.PLAYER_NAME)) {
            // Quien ya es jugador no vuelve a quedar como aspirante.
            grant(user, Role.PLAYER_APPLICANT_NAME);
        }
        return authService.me(userId);
    }

    // Lo llama ms_torneos_deportiva, con el JWT del administrador, en el momento de aprobar la solicitud
    // de userId: deja de ser aspirante y pasa a ser jugador. Solo responde a quien puede aprobar
    // solicitudes, así nadie se da el rol Jugador llamando aquí directamente.
    @Transactional
    public PlayerAccountResponseDTO approvePlayer(Long callerId, Long userId) {
        if (!permissionService.hasPermission(callerId, HttpMethodType.PATCH, APPROVE_REQUEST_URL)) {
            throw new ApplicationException(
                    ErrorCase.FORBIDDEN,
                    "Ninguno de tus roles tiene permiso para aprobar solicitudes de jugador"
            );
        }
        User user = findUser(userId);
        if (!user.isEnabled()) {
            throw new ApplicationException(
                    ErrorCase.INVALID_OPERATION,
                    "La cuenta de " + user.getName() + " está desactivada: actívala antes de aprobarla como jugador"
            );
        }
        grant(user, Role.PLAYER_NAME);
        revoke(user, Role.PLAYER_APPLICANT_NAME);

        // Antes de leer, se envían a la base los cambios de arriba.
        userRoleRepository.flush();
        List<String> roles = userRoleRepository.findAllByUserId(userId).stream()
                .map(userRole -> userRole.getRole().getName())
                .toList();
        return new PlayerAccountResponseDTO(user.getId(), user.getEmail(), roles);
    }

    private void grant(User user, String roleName) {
        Role role = findRole(roleName);
        if (userRoleRepository.existsByUserIdAndRoleId(user.getId(), role.getId())) {
            return;
        }
        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(role);
        userRoleRepository.save(userRole);
    }

    private void revoke(User user, String roleName) {
        roleRepository.findByNameIgnoreCase(roleName)
                .flatMap(role -> userRoleRepository.findByUserIdAndRoleId(user.getId(), role.getId()))
                .ifPresent(userRoleRepository::delete);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApplicationException(
                        ErrorCase.NOT_FOUND,
                        "Usuario no encontrado con id: " + id
                ));
    }

    // Los crea DatabaseSeeder al arrancar; solo faltan si alguien los eliminó a mano.
    private Role findRole(String name) {
        return roleRepository.findByNameIgnoreCase(name)
                .orElseThrow(() -> new ApplicationException(
                        ErrorCase.NOT_FOUND,
                        "No existe el rol " + name + ": reinicia ms_torneos_security para que se vuelva a crear"
                ));
    }
}
