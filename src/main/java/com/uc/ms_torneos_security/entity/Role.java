package com.uc.ms_torneos_security.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
public class Role {

    // Rol que crea DatabaseSeeder con todos los permisos del módulo de seguridad.
    // AdminGuard lo protege para que la plataforma nunca se quede sin quien la administre.
    public static final String ADMIN_NAME = "Administrador";

    // Roles que crea DatabaseSeeder para las HU de hinchas y jugadores. El chat (HU-GH-01) los usa para
    // saber si un contacto es hincha o jugador.
    public static final String FAN_NAME = "Aficionado";

    public static final String PLAYER_NAME = "Jugador";

    // Rol temporal de quien eligió "soy jugador" al completar su perfil y espera que un administrador lo
    // valide: solo deja enviar y consultar su solicitud en ms_torneos_deportiva. Al aprobarla se cambia
    // por PLAYER_NAME.
    public static final String PLAYER_APPLICANT_NAME = "Aspirante a jugador";

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    @Column(
            nullable = false,
            unique = true,
            length = 50
    )
    private String name;

    @Column(
            nullable = false,
            length = 255
    )
    private String description;

    // Sin cascade: eliminar un rol nunca debe borrar usuarios ni asignaciones en cadena.
    @OneToMany(
            mappedBy = "role",
            fetch = FetchType.LAZY
    )
    private List<UserRole> userRoles = new ArrayList<>();

    // Con cascade: la matriz de permisos es configuración del propio rol. Al eliminar el rol
    // se borran sus asignaciones, pero los permisos siguen existiendo en el sistema.
    @OneToMany(
            mappedBy = "role",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<RolePermission> rolePermissions = new ArrayList<>();
}
