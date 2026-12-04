package com.uc.ms_torneos_security.dto.chatcontact;

// Un usuario visto como contacto del chat (HU-GH-01), para ms_torneos_deportiva: quién es, si su cuenta
// está activa y si es hincha o jugador. kind es "JUGADOR" si tiene el rol Jugador, "HINCHA" si tiene el
// rol Aficionado y null si no tiene ninguno de los dos. photo es la foto de su perfil ("data:image/...")
// o null. No expone sus roles ni sus permisos. Si no es hincha ni jugador (y no es quien pregunta), name
// y photo van en null.
public record ChatContactResponseDTO(
        Long id,
        String name,
        String email,
        boolean enabled,
        String kind,
        String photo) {
}
