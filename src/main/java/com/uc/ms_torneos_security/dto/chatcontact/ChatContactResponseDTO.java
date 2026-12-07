package com.uc.ms_torneos_security.dto.chatcontact;

import java.util.List;

// Un usuario visto como contacto del chat (HU-GH-01), para ms_torneos_deportiva: quién es, si su cuenta
// está activa y si es hincha o jugador. kinds trae todos sus tipos, el jugador primero: "JUGADOR" si
// tiene el rol Jugador y "HINCHA" si tiene el rol Aficionado; quien es las dos cosas (herencia Usuario →
// Hincha / Jugador) trae ["JUGADOR", "HINCHA"], y quien no es ninguna, una lista vacía. kind es el
// primero de esa lista o null. photo es la foto de su perfil ("data:image/...") o null. No expone sus
// roles ni sus permisos. Si no es hincha ni jugador (y no es quien pregunta), name y photo van en null.
public record ChatContactResponseDTO(
        Long id,
        String name,
        String email,
        boolean enabled,
        String kind,
        List<String> kinds,
        String photo) {
}
