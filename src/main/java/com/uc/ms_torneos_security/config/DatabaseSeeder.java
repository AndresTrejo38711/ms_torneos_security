package com.uc.ms_torneos_security.config;

import com.uc.ms_torneos_security.entity.AuthProvider;
import com.uc.ms_torneos_security.entity.HttpMethodType;
import com.uc.ms_torneos_security.entity.ModuleType;
import com.uc.ms_torneos_security.entity.Operation;
import com.uc.ms_torneos_security.entity.Permission;
import com.uc.ms_torneos_security.entity.PermissionEndpoint;
import com.uc.ms_torneos_security.entity.Role;
import com.uc.ms_torneos_security.entity.RolePermission;
import com.uc.ms_torneos_security.entity.User;
import com.uc.ms_torneos_security.entity.UserRole;
import com.uc.ms_torneos_security.repository.PermissionEndpointRepository;
import com.uc.ms_torneos_security.repository.PermissionRepository;
import com.uc.ms_torneos_security.repository.RolePermissionRepository;
import com.uc.ms_torneos_security.repository.RoleRepository;
import com.uc.ms_torneos_security.repository.UserRepository;
import com.uc.ms_torneos_security.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Al arrancar deja listos los permisos de la plataforma, los roles iniciales y el usuario administrador.
// Sin esto, con la API protegida nadie podría entrar.
// Solo crea lo que falta: si algo ya existe (por ejemplo, el administrador cambió un permiso), lo respeta.
// Eso incluye los endpoints: si a un permiso le falta uno de los de esta lista (porque el microservicio
// agregó la ruta o porque alguien lo quitó), se le vuelve a agregar en el siguiente arranque, salvo que
// ese endpoint ya esté registrado en otro permiso. Así una ruta nueva queda protegida con solo sumarla
// aquí y reiniciar, sin tocar los roles que ya tienen el permiso.
//
// Los permisos de los otros microservicios también se siembran aquí, porque es aquí donde se guardan
// y se validan: ms_torneos_deportiva no tiene tablas de permisos, solo le pregunta a este servicio
// (POST /api/internal/security/permissions-validation) si el usuario puede llamar cada URL.
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSeeder implements CommandLineRunner {

    private static final String ADMIN_ROLE = Role.ADMIN_NAME;

    // Rol de las HU de los Anexos 2, 3 y 4 ("Como administrador deportivo..."): los módulos
    // GESTION_DEPORTIVA, GESTION_COMPETENCIAS y GESTION_ESCENARIOS.
    private static final String SPORTS_ADMIN_ROLE = "Administrador deportivo";

    // Rol de las HU que dicen "Como aficionado..." (Anexo 3: métodos de pago y apuestas; Anexo 4: boletos).
    // Se crea aquí. Quien se registra queda sin rol y lo recibe al elegir "soy hincha" en "Completa tu
    // perfil" (AccountTypeService); el administrador también lo puede asignar a mano.
    private static final String FAN_ROLE = Role.FAN_NAME;

    // Rol de los jugadores con cuenta en la plataforma (HU-GH-01: "chatear con otros hinchas o
    // jugadores"). Se recibe cuando un administrador aprueba la solicitud de jugador en
    // ms_torneos_deportiva, que ahí mismo enlaza la cuenta con la ficha del jugador (players.user_id).
    private static final String PLAYER_ROLE = Role.PLAYER_NAME;

    // Rol temporal de quien eligió "soy jugador" y espera esa aprobación: solo deja enviar, consultar y
    // corregir su propia solicitud.
    private static final String PLAYER_APPLICANT_ROLE = Role.PLAYER_APPLICANT_NAME;

    // Permisos de COMPETITIONS_PERMISSIONS que el Aficionado también necesita: el catálogo de métodos de
    // pago (para elegir el tipo al registrar el suyo) y ver el seguimiento en vivo de un partido (la
    // HU-GC-09 es "como administrador deportivo e hincha"; el hincha mira, no mueve nada).
    private static final Map<String, Set<Operation>> FAN_SHARED = Map.of(
            "metodos-pago", Set.of(Operation.LIST),
            "seguimiento", Set.of(Operation.LIST, Operation.VIEW));

    // Un permiso por recurso + operación; cada uno con todos los endpoints que lo ejercen.
    // Módulo ADMINISTRACION: este microservicio.
    private static final List<PermissionSeed> SECURITY_PERMISSIONS = List.of(
            permission("usuarios", Operation.VIEW, get("/api/users/{id}"), get("/api/users/{id}/detail")),
            permission("usuarios", Operation.LIST, get("/api/users")),
            permission("usuarios", Operation.CREATE, post("/api/users")),
            permission("usuarios", Operation.UPDATE, put("/api/users/{id}"),
                    patch("/api/users/{id}/disable"), patch("/api/users/{id}/enable")),
            permission("usuarios", Operation.DELETE, delete("/api/users/{id}")),

            permission("perfiles", Operation.VIEW, get("/api/users/{userId}/profile")),
            permission("perfiles", Operation.CREATE, post("/api/users/{userId}/profile")),
            permission("perfiles", Operation.UPDATE, put("/api/users/{userId}/profile")),
            permission("perfiles", Operation.DELETE, delete("/api/users/{userId}/profile")),

            permission("roles", Operation.VIEW, get("/api/roles/{id}")),
            permission("roles", Operation.LIST, get("/api/roles")),
            permission("roles", Operation.CREATE, post("/api/roles")),
            permission("roles", Operation.UPDATE, put("/api/roles/{id}")),
            permission("roles", Operation.DELETE, delete("/api/roles/{id}")),

            permission("permisos", Operation.VIEW, get("/api/permissions/{id}")),
            permission("permisos", Operation.LIST, get("/api/permissions")),
            permission("permisos", Operation.CREATE, post("/api/permissions")),
            permission("permisos", Operation.UPDATE, put("/api/permissions/{id}")),
            permission("permisos", Operation.DELETE, delete("/api/permissions/{id}")),

            permission("asignacion-roles", Operation.LIST, get("/api/user-roles"),
                    get("/api/user-roles/users/{userId}"), get("/api/user-roles/roles/{roleId}"),
                    get("/api/user-roles/roles/{roleId}/available-users")),
            permission("asignacion-roles", Operation.CREATE, post("/api/user-roles")),
            permission("asignacion-roles", Operation.DELETE, delete("/api/user-roles/{userId}/{roleId}")),

            permission("asignacion-permisos", Operation.VIEW, get("/api/role-permissions/roles/{roleId}/matrix"),
                    get("/api/role-permissions/users/{userId}/effective")),
            permission("asignacion-permisos", Operation.LIST, get("/api/role-permissions"),
                    get("/api/role-permissions/roles/{roleId}"),
                    get("/api/role-permissions/permissions/{permissionId}")),
            permission("asignacion-permisos", Operation.CREATE, post("/api/role-permissions")),
            permission("asignacion-permisos", Operation.UPDATE, put("/api/role-permissions/roles/{roleId}/matrix")),
            permission("asignacion-permisos", Operation.DELETE, delete("/api/role-permissions/{roleId}/{permissionId}"))
    );

    // Módulo GESTION_DEPORTIVA: ms_torneos_deportiva (Anexo 2), con su prefijo /api/deportiva.
    private static final String SPORTS = "/api/deportiva";

    private static final List<PermissionSeed> SPORTS_PERMISSIONS = List.of(
            // HU-GD-01
            permission("deportes", Operation.VIEW, get(SPORTS + "/sports/{id}")),
            permission("deportes", Operation.LIST, get(SPORTS + "/sports")),
            permission("deportes", Operation.CREATE, post(SPORTS + "/sports")),
            permission("deportes", Operation.UPDATE, put(SPORTS + "/sports/{id}"),
                    patch(SPORTS + "/sports/{id}/disable"), patch(SPORTS + "/sports/{id}/enable")),
            permission("deportes", Operation.DELETE, delete(SPORTS + "/sports/{id}")),

            // HU-GD-02
            permission("equipos", Operation.VIEW, get(SPORTS + "/teams/{id}")),
            permission("equipos", Operation.LIST, get(SPORTS + "/teams")),
            permission("equipos", Operation.CREATE, post(SPORTS + "/teams")),
            permission("equipos", Operation.UPDATE, put(SPORTS + "/teams/{id}"),
                    patch(SPORTS + "/teams/{id}/disable"), patch(SPORTS + "/teams/{id}/enable")),
            permission("equipos", Operation.DELETE, delete(SPORTS + "/teams/{id}")),

            // HU-GD-03
            permission("asignacion-deportes", Operation.LIST, get(SPORTS + "/team-sports/teams/{teamId}"),
                    get(SPORTS + "/team-sports/sports/{sportId}")),
            permission("asignacion-deportes", Operation.CREATE, post(SPORTS + "/team-sports")),
            permission("asignacion-deportes", Operation.DELETE, delete(SPORTS + "/team-sports/{teamId}/{sportId}")),

            // HU-GD-04 (LIST incluye la búsqueda GET /players?search=, que usa el perfil deportivo)
            permission("jugadores", Operation.VIEW, get(SPORTS + "/players/{id}")),
            permission("jugadores", Operation.LIST, get(SPORTS + "/players")),
            permission("jugadores", Operation.CREATE, post(SPORTS + "/players")),
            permission("jugadores", Operation.UPDATE, put(SPORTS + "/players/{id}"),
                    patch(SPORTS + "/players/{id}/disable"), patch(SPORTS + "/players/{id}/enable")),
            permission("jugadores", Operation.DELETE, delete(SPORTS + "/players/{id}")),

            // HU-GD-05 (retirar cierra el contrato: es una actualización, no un borrado)
            permission("contratos", Operation.LIST, get(SPORTS + "/team-players/teams/{teamId}"),
                    get(SPORTS + "/team-players/players/{playerId}")),
            permission("contratos", Operation.CREATE, post(SPORTS + "/team-players")),
            permission("contratos", Operation.UPDATE, patch(SPORTS + "/team-players/{id}/retire")),

            // HU-GD-06
            permission("habilidades", Operation.VIEW, get(SPORTS + "/skills/{id}")),
            permission("habilidades", Operation.LIST, get(SPORTS + "/skills")),
            permission("habilidades", Operation.CREATE, post(SPORTS + "/skills")),
            permission("habilidades", Operation.UPDATE, put(SPORTS + "/skills/{id}"),
                    patch(SPORTS + "/skills/{id}/disable"), patch(SPORTS + "/skills/{id}/enable")),
            permission("habilidades", Operation.DELETE, delete(SPORTS + "/skills/{id}")),

            // HU-GD-07
            permission("asignacion-habilidades", Operation.LIST, get(SPORTS + "/player-skills/players/{playerId}"),
                    get(SPORTS + "/player-skills/skills/{skillId}")),
            permission("asignacion-habilidades", Operation.CREATE, post(SPORTS + "/player-skills")),
            // Cambiar el nivel (1-100) que el jugador tiene en una habilidad.
            permission("asignacion-habilidades", Operation.UPDATE,
                    patch(SPORTS + "/player-skills/{playerId}/{skillId}")),
            permission("asignacion-habilidades", Operation.DELETE,
                    delete(SPORTS + "/player-skills/{playerId}/{skillId}")),

            // HU-GD-08
            permission("perfil-deportivo", Operation.VIEW, get(SPORTS + "/players/{id}/profile")),

            // Herencia Usuario → Jugador: las solicitudes de quienes se registraron como jugador. Aprobar
            // (enlaza la cuenta con su ficha o la crea) y rechazar son actualizaciones.
            permission("solicitudes-jugador", Operation.VIEW, get(SPORTS + "/player-requests/{id}")),
            permission("solicitudes-jugador", Operation.LIST, get(SPORTS + "/player-requests")),
            permission("solicitudes-jugador", Operation.UPDATE,
                    patch(SPORTS + "/player-requests/{id}/approve"),
                    patch(SPORTS + "/player-requests/{id}/reject"))
    );

    // Herencia Usuario → Jugador, lo que hace sobre sí mismo quien pidió ser jugador (también
    // GESTION_DEPORTIVA): enviar su solicitud con los datos de su ficha, consultarla y corregirla. Va al
    // rol "Aspirante a jugador" y al Jugador: a quien un administrador le dio el rol Jugador a mano
    // todavía le falta enviar sus datos para que su cuenta quede ligada a su ficha. Quien ya tiene la
    // ficha ligada no puede enviar otra ni cambiar la aprobada: eso lo rechaza ms_torneos_deportiva.
    private static final List<PermissionSeed> PLAYER_ACCOUNT_PERMISSIONS = List.of(
            permission("solicitud-jugador", Operation.VIEW, get(SPORTS + "/player-requests/me")),
            permission("solicitud-jugador", Operation.CREATE, post(SPORTS + "/player-requests")),
            permission("solicitud-jugador", Operation.UPDATE, put(SPORTS + "/player-requests/me"))
    );

    // Módulo GESTION_COMPETENCIAS: también ms_torneos_deportiva (Anexo 3), con el mismo prefijo.
    private static final List<PermissionSeed> COMPETITIONS_PERMISSIONS = List.of(
            // HU-GC-01
            permission("torneos", Operation.VIEW, get(SPORTS + "/tournaments/{id}")),
            permission("torneos", Operation.LIST, get(SPORTS + "/tournaments")),
            permission("torneos", Operation.CREATE, post(SPORTS + "/tournaments")),
            permission("torneos", Operation.UPDATE, put(SPORTS + "/tournaments/{id}"),
                    patch(SPORTS + "/tournaments/{id}/disable"), patch(SPORTS + "/tournaments/{id}/enable")),
            permission("torneos", Operation.DELETE, delete(SPORTS + "/tournaments/{id}")),

            // HU-GC-02 (inscribir recibe uno o varios equipos en la misma petición)
            permission("inscripciones", Operation.LIST,
                    get(SPORTS + "/tournament-teams/tournaments/{tournamentId}"),
                    get(SPORTS + "/tournament-teams/teams/{teamId}")),
            permission("inscripciones", Operation.CREATE, post(SPORTS + "/tournament-teams")),
            permission("inscripciones", Operation.DELETE,
                    delete(SPORTS + "/tournament-teams/{tournamentId}/{teamId}")),

            // HU-GC-03 y HU-GC-05 (las fases de grupos y las finales usan las mismas rutas; reordenar
            // es una actualización)
            permission("fases", Operation.VIEW, get(SPORTS + "/phases/{id}")),
            permission("fases", Operation.LIST, get(SPORTS + "/phases/tournaments/{tournamentId}")),
            permission("fases", Operation.CREATE, post(SPORTS + "/phases")),
            permission("fases", Operation.UPDATE, put(SPORTS + "/phases/{id}"),
                    put(SPORTS + "/phases/tournaments/{tournamentId}/order")),
            permission("fases", Operation.DELETE, delete(SPORTS + "/phases/{id}")),

            // HU-GC-04 (cada grupo trae sus equipos al consultarlo)
            permission("grupos", Operation.VIEW, get(SPORTS + "/groups/{id}")),
            permission("grupos", Operation.LIST, get(SPORTS + "/groups/phases/{phaseId}")),
            permission("grupos", Operation.CREATE, post(SPORTS + "/groups")),
            permission("grupos", Operation.UPDATE, put(SPORTS + "/groups/{id}")),
            permission("grupos", Operation.DELETE, delete(SPORTS + "/groups/{id}")),
            permission("asignacion-grupos", Operation.CREATE, post(SPORTS + "/group-teams")),
            permission("asignacion-grupos", Operation.DELETE,
                    delete(SPORTS + "/group-teams/{groupId}/{teamId}")),

            // HU-GC-06 (iniciar y cancelar un partido cambian su estado: son actualizaciones)
            permission("partidos", Operation.VIEW, get(SPORTS + "/matches/{id}")),
            permission("partidos", Operation.LIST, get(SPORTS + "/matches"),
                    get(SPORTS + "/matches/phases/{phaseId}"),
                    get(SPORTS + "/matches/tournaments/{tournamentId}")),
            permission("partidos", Operation.CREATE, post(SPORTS + "/matches")),
            permission("partidos", Operation.UPDATE, put(SPORTS + "/matches/{id}"),
                    patch(SPORTS + "/matches/{id}/start"), patch(SPORTS + "/matches/{id}/cancel")),
            permission("partidos", Operation.DELETE, delete(SPORTS + "/matches/{id}")),

            // HU-GC-07 (el resultado se registra y se corrige con la misma ruta, y se consulta con el
            // partido; va aparte de partidos para poder dar "registrar resultados" sin "editar partidos")
            permission("resultados", Operation.UPDATE, put(SPORTS + "/matches/{id}/result")),
            permission("anotaciones", Operation.VIEW, get(SPORTS + "/scores/{id}")),
            permission("anotaciones", Operation.LIST, get(SPORTS + "/scores/matches/{matchId}")),
            permission("anotaciones", Operation.CREATE, post(SPORTS + "/scores")),
            permission("anotaciones", Operation.UPDATE, put(SPORTS + "/scores/{id}")),
            permission("anotaciones", Operation.DELETE, delete(SPORTS + "/scores/{id}")),

            // HU-GC-08 (solo consulta: fases, tablas, llaves, partidos y anotaciones del torneo en una
            // sola respuesta, así basta un permiso para ver el desarrollo)
            permission("desarrollo-torneos", Operation.VIEW, get(SPORTS + "/tournaments/{id}/development")),

            // HU-GC-09: seguimiento en vivo del partido. Consultar (la lista de partidos con seguimiento,
            // la pizarra, su historial y las fotos de los jugadores) también lo puede el Aficionado; iniciar,
            // pausar, finalizar, registrar posiciones y simular el partido desde la pizarra, solo el administrador.
            permission("seguimiento", Operation.LIST, get(SPORTS + "/tracking/matches")),
            permission("seguimiento", Operation.VIEW, get(SPORTS + "/tracking/matches/{matchId}"),
                    get(SPORTS + "/tracking/matches/{matchId}/positions"),
                    get(SPORTS + "/tracking/matches/{matchId}/photos")),
            permission("seguimiento", Operation.UPDATE, patch(SPORTS + "/tracking/matches/{matchId}/start"),
                    patch(SPORTS + "/tracking/matches/{matchId}/pause"),
                    patch(SPORTS + "/tracking/matches/{matchId}/finish"),
                    post(SPORTS + "/tracking/matches/{matchId}/positions"),
                    patch(SPORTS + "/tracking/matches/{matchId}/simulation/start"),
                    patch(SPORTS + "/tracking/matches/{matchId}/simulation/stop")),

            // HU-GC-10: catálogo de métodos de pago (se siembra en ms_torneos_deportiva, solo se consulta)
            permission("metodos-pago", Operation.LIST, get(SPORTS + "/payment-methods")),

            // HU-GC-11, lo del administrador: fijar las cuotas de un partido (y abrir o cerrar sus
            // apuestas) y consultar las apuestas de un partido
            permission("cuotas", Operation.UPDATE, put(SPORTS + "/matches/{id}/betting")),
            permission("apuestas-partido", Operation.LIST, get(SPORTS + "/bets/matches/{matchId}"))
    );

    // Lo que el aficionado gestiona sobre sí mismo (también GESTION_COMPETENCIAS). Van al rol Aficionado,
    // no al Administrador deportivo: cada aficionado solo ve y cambia lo suyo.
    private static final List<PermissionSeed> FAN_PERMISSIONS = List.of(
            // HU-GC-10 (activar y desactivar son actualizaciones)
            permission("metodos-pago-aficionado", Operation.VIEW, get(SPORTS + "/fan-payment-methods/{id}")),
            permission("metodos-pago-aficionado", Operation.LIST, get(SPORTS + "/fan-payment-methods")),
            permission("metodos-pago-aficionado", Operation.CREATE, post(SPORTS + "/fan-payment-methods")),
            permission("metodos-pago-aficionado", Operation.UPDATE, put(SPORTS + "/fan-payment-methods/{id}"),
                    patch(SPORTS + "/fan-payment-methods/{id}/disable"),
                    patch(SPORTS + "/fan-payment-methods/{id}/enable")),
            permission("metodos-pago-aficionado", Operation.DELETE, delete(SPORTS + "/fan-payment-methods/{id}")),

            // HU-GC-11 (listar incluye los partidos que reciben apuestas; modificar y cancelar una
            // apuesta son actualizaciones; no hay eliminar: una apuesta es historial)
            permission("apuestas", Operation.VIEW, get(SPORTS + "/bets/{id}")),
            permission("apuestas", Operation.LIST, get(SPORTS + "/bets"), get(SPORTS + "/betting/matches")),
            permission("apuestas", Operation.CREATE, post(SPORTS + "/bets")),
            permission("apuestas", Operation.UPDATE, put(SPORTS + "/bets/{id}"),
                    patch(SPORTS + "/bets/{id}/cancel")),

            // Herencia Usuario → Hincha: registrar su perfil de hincha (su fila en fans, con el id de su
            // usuario) al completar el perfil.
            permission("perfil-hincha", Operation.CREATE, post(SPORTS + "/fans/me"))
    );

    // Módulo GESTION_ESCENARIOS: también ms_torneos_deportiva (Anexo 4), con el mismo prefijo.
    private static final List<PermissionSeed> VENUES_PERMISSIONS = List.of(
            // HU-GE-01 (el detalle trae los escenarios de adentro y las localidades; activar y
            // desactivar son actualizaciones)
            permission("escenarios", Operation.VIEW, get(SPORTS + "/venues/{id}")),
            permission("escenarios", Operation.LIST, get(SPORTS + "/venues")),
            permission("escenarios", Operation.CREATE, post(SPORTS + "/venues")),
            permission("escenarios", Operation.UPDATE, put(SPORTS + "/venues/{id}"),
                    patch(SPORTS + "/venues/{id}/disable"), patch(SPORTS + "/venues/{id}/enable")),
            permission("escenarios", Operation.DELETE, delete(SPORTS + "/venues/{id}")),

            // HU-GE-02 (asignar recibe uno o varios escenarios en la misma petición)
            permission("escenarios-torneo", Operation.LIST,
                    get(SPORTS + "/tournament-venues/tournaments/{tournamentId}"),
                    get(SPORTS + "/tournament-venues/venues/{venueId}")),
            permission("escenarios-torneo", Operation.CREATE, post(SPORTS + "/tournament-venues")),
            permission("escenarios-torneo", Operation.DELETE,
                    delete(SPORTS + "/tournament-venues/{tournamentId}/{venueId}")),

            // HU-GE-03
            permission("localidades", Operation.VIEW, get(SPORTS + "/localities/{id}")),
            permission("localidades", Operation.LIST, get(SPORTS + "/localities/venues/{venueId}")),
            permission("localidades", Operation.CREATE, post(SPORTS + "/localities")),
            permission("localidades", Operation.UPDATE, put(SPORTS + "/localities/{id}"),
                    patch(SPORTS + "/localities/{id}/disable"), patch(SPORTS + "/localities/{id}/enable")),
            permission("localidades", Operation.DELETE, delete(SPORTS + "/localities/{id}")),

            // HU-GE-04, lo del administrador: configurar la venta de entradas de un partido (precio por
            // localidad, abrirla o cerrarla) y consultar los boletos vendidos de un partido
            permission("venta-entradas", Operation.VIEW, get(SPORTS + "/matches/{id}/ticketing")),
            permission("venta-entradas", Operation.UPDATE, put(SPORTS + "/matches/{id}/ticketing")),
            permission("boletos-partido", Operation.LIST, get(SPORTS + "/tickets/matches/{matchId}")),

            // HU-GE-05 (los aficionados que siguen a un equipo)
            permission("aficionados-equipo", Operation.LIST, get(SPORTS + "/fan-teams/teams/{teamId}/fans"))
    );

    // Lo que el aficionado hace sobre sí mismo en el Anexo 4 (también GESTION_ESCENARIOS). Va al rol
    // Aficionado, no al Administrador deportivo.
    private static final List<PermissionSeed> VENUE_FAN_PERMISSIONS = List.of(
            // HU-GE-04 (listar incluye los partidos que venden boletos; actualizar es confirmar el pago
            // en ePayco; no hay eliminar: un boleto es historial)
            permission("boletos", Operation.VIEW, get(SPORTS + "/tickets/{id}")),
            permission("boletos", Operation.LIST, get(SPORTS + "/tickets"), get(SPORTS + "/ticketing/matches")),
            permission("boletos", Operation.CREATE, post(SPORTS + "/tickets")),
            permission("boletos", Operation.UPDATE, post(SPORTS + "/tickets/payments/{reference}/confirm")),

            // HU-GE-05 (listar incluye los equipos que puede seguir; crear es seguir uno o varios y
            // eliminar es dejar de seguir uno)
            permission("equipos-interes", Operation.LIST, get(SPORTS + "/fan-teams"), get(SPORTS + "/fan-teams/teams")),
            permission("equipos-interes", Operation.CREATE, post(SPORTS + "/fan-teams")),
            permission("equipos-interes", Operation.DELETE, delete(SPORTS + "/fan-teams/{teamId}"))
    );

    // Módulo COMUNICACION (HU-GH-01): el chat privado entre dos usuarios, en ms_torneos_deportiva. Va al
    // Aficionado y al Jugador. Cada uno solo ve sus conversaciones. Crear es iniciar una conversación o
    // enviar un mensaje; actualizar es marcar como leídos. No hay eliminar: los mensajes son historial.
    private static final List<PermissionSeed> CHAT_PERMISSIONS = List.of(
            permission("chat", Operation.LIST, get(SPORTS + "/chat/conversations")),
            permission("chat", Operation.VIEW, get(SPORTS + "/chat/conversations/{id}/messages")),
            permission("chat", Operation.CREATE, post(SPORTS + "/chat/conversations"),
                    post(SPORTS + "/chat/conversations/{id}/messages")),
            permission("chat", Operation.UPDATE, patch(SPORTS + "/chat/conversations/{id}/read"))
    );

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    private final PermissionRepository permissionRepository;

    private final PermissionEndpointRepository permissionEndpointRepository;

    private final UserRoleRepository userRoleRepository;

    private final RolePermissionRepository rolePermissionRepository;

    private final PasswordEncoder passwordEncoder;

    @Value("${security.admin.email}")
    private String adminEmail;

    @Value("${security.admin.password}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        SeededPermissions security = findOrCreatePermissions(ModuleType.ADMINISTRACION, SECURITY_PERMISSIONS);
        SeededPermissions sports = findOrCreatePermissions(ModuleType.GESTION_DEPORTIVA, SPORTS_PERMISSIONS);
        SeededPermissions playerAccount = findOrCreatePermissions(
                ModuleType.GESTION_DEPORTIVA, PLAYER_ACCOUNT_PERMISSIONS);
        SeededPermissions competitions = findOrCreatePermissions(
                ModuleType.GESTION_COMPETENCIAS, COMPETITIONS_PERMISSIONS);
        SeededPermissions fans = findOrCreatePermissions(ModuleType.GESTION_COMPETENCIAS, FAN_PERMISSIONS);
        SeededPermissions venues = findOrCreatePermissions(ModuleType.GESTION_ESCENARIOS, VENUES_PERMISSIONS);
        SeededPermissions venueFans = findOrCreatePermissions(ModuleType.GESTION_ESCENARIOS, VENUE_FAN_PERMISSIONS);
        SeededPermissions chat = findOrCreatePermissions(ModuleType.COMUNICACION, CHAT_PERMISSIONS);

        // El Administrador tiene todos los permisos. Si le falta alguno, se le vuelve a dar en cada arranque.
        Role adminRole = roleRepository.findByNameIgnoreCase(ADMIN_ROLE)
                .orElseGet(() -> createRole(ADMIN_ROLE, "Acceso total a la plataforma"));
        grant(adminRole, security.all());
        grant(adminRole, sports.all());
        grant(adminRole, playerAccount.all());
        grant(adminRole, competitions.all());
        grant(adminRole, fans.all());
        grant(adminRole, venues.all());
        grant(adminRole, venueFans.all());
        grant(adminRole, chat.all());

        // El Administrador deportivo recibe todos sus permisos cuando se crea el rol. Después, solo los
        // permisos que se crean en este arranque (por ejemplo, los de un anexo nuevo): a los que ya
        // existían no se les cambia nada, así que si alguien se los quitó o se los dio desde la
        // matriz, el seeder lo respeta.
        Role sportsAdminRole = roleRepository.findByNameIgnoreCase(SPORTS_ADMIN_ROLE).orElse(null);
        if (sportsAdminRole == null) {
            sportsAdminRole = createRole(SPORTS_ADMIN_ROLE,
                    "Gestiona deportes, equipos, jugadores, habilidades, torneos, competencias y escenarios");
            grant(sportsAdminRole, sports.all());
            grant(sportsAdminRole, competitions.all());
            grant(sportsAdminRole, venues.all());
            log.info("Rol {} creado con {} permisos", SPORTS_ADMIN_ROLE,
                    sports.all().size() + competitions.all().size() + venues.all().size());
        } else {
            List<Permission> created = new ArrayList<>(sports.created());
            created.addAll(competitions.created());
            created.addAll(venues.created());
            if (!created.isEmpty()) {
                grant(sportsAdminRole, created);
                log.info("Rol {}: recibió {} permisos nuevos", SPORTS_ADMIN_ROLE, created.size());
            }
        }

        seedFanRole(competitions, fans, venueFans, chat);
        seedPlayerRole(chat, playerAccount);
        seedPlayerApplicantRole(playerAccount);

        User admin = findOrCreateAdmin();
        if (!userRoleRepository.existsByUserIdAndRoleId(admin.getId(), adminRole.getId())) {
            UserRole userRole = new UserRole();
            userRole.setUser(admin);
            userRole.setRole(adminRole);
            userRoleRepository.save(userRole);
        }

        log.info("Administrador listo: {} con el rol {} ({} permisos)", adminEmail, ADMIN_ROLE,
                security.all().size() + sports.all().size() + playerAccount.all().size()
                        + competitions.all().size() + fans.all().size()
                        + venues.all().size() + venueFans.all().size() + chat.all().size());
    }

    // Igual que el Administrador deportivo: todos sus permisos al crear el rol y, después, solo los que
    // se crean en este arranque. Sus permisos son los del aficionado (Anexos 3 y 4), los compartidos
    // del catálogo y el chat.
    private void seedFanRole(SeededPermissions competitions, SeededPermissions fans,
                             SeededPermissions venueFans, SeededPermissions chat) {
        Role fanRole = roleRepository.findByNameIgnoreCase(FAN_ROLE).orElse(null);
        if (fanRole == null) {
            fanRole = createRole(FAN_ROLE, "Gestiona sus métodos de pago, sus apuestas, sus boletos y sus equipos de interés, sigue los partidos en vivo y chatea con hinchas y jugadores");
            List<Permission> all = new ArrayList<>(fans.all());
            all.addAll(venueFans.all());
            all.addAll(sharedWithFans(competitions.all()));
            all.addAll(chat.all());
            grant(fanRole, all);
            log.info("Rol {} creado con {} permisos", FAN_ROLE, all.size());
            return;
        }
        List<Permission> created = new ArrayList<>(fans.created());
        created.addAll(venueFans.created());
        created.addAll(sharedWithFans(competitions.created()));
        created.addAll(chat.created());
        if (!created.isEmpty()) {
            grant(fanRole, created);
            log.info("Rol {}: recibió {} permisos nuevos", FAN_ROLE, created.size());
        }
    }

    // El Jugador: el chat (HU-GH-01) y su solicitud (la aprobada, o la que envía para ligar su ficha si
    // el rol se lo dieron a mano). Mismo criterio que los otros roles: todo al crearlo y, después, solo
    // los permisos nuevos de su lista.
    private void seedPlayerRole(SeededPermissions chat, SeededPermissions playerAccount) {
        Role playerRole = roleRepository.findByNameIgnoreCase(PLAYER_ROLE).orElse(null);
        if (playerRole == null) {
            playerRole = createRole(PLAYER_ROLE, "Chatea con hinchas y otros jugadores de la plataforma");
            List<Permission> all = new ArrayList<>(chat.all());
            all.addAll(playerAccount.all());
            grant(playerRole, all);
            log.info("Rol {} creado con {} permisos", PLAYER_ROLE, all.size());
            return;
        }
        List<Permission> created = new ArrayList<>(chat.created());
        created.addAll(playerAccount.created());
        if (!created.isEmpty()) {
            grant(playerRole, created);
            log.info("Rol {}: recibió {} permisos nuevos", PLAYER_ROLE, created.size());
        }
    }

    // El aspirante a jugador: solo su solicitud. Nada más de la plataforma hasta que lo aprueben.
    private void seedPlayerApplicantRole(SeededPermissions playerAccount) {
        Role applicantRole = roleRepository.findByNameIgnoreCase(PLAYER_APPLICANT_ROLE).orElse(null);
        if (applicantRole == null) {
            applicantRole = createRole(PLAYER_APPLICANT_ROLE,
                    "Se registró como jugador y espera que un administrador lo valide: solo puede enviar y consultar su solicitud");
            grant(applicantRole, playerAccount.all());
            log.info("Rol {} creado con {} permisos", PLAYER_APPLICANT_ROLE, playerAccount.all().size());
            return;
        }
        if (!playerAccount.created().isEmpty()) {
            grant(applicantRole, playerAccount.created());
            log.info("Rol {}: recibió {} permisos nuevos", PLAYER_APPLICANT_ROLE, playerAccount.created().size());
        }
    }

    private static List<Permission> sharedWithFans(List<Permission> permissions) {
        return permissions.stream()
                .filter(permission -> FAN_SHARED.getOrDefault(permission.getModel(), Set.of())
                        .contains(permission.getOperation()))
                .toList();
    }

    private Role createRole(String name, String description) {
        Role role = new Role();
        role.setName(name);
        role.setDescription(description);
        return roleRepository.save(role);
    }

    // Devuelve todos los permisos de la lista y, aparte, los que no existían y se crearon ahora.
    private SeededPermissions findOrCreatePermissions(ModuleType module, List<PermissionSeed> seeds) {
        List<Permission> all = new ArrayList<>();
        List<Permission> created = new ArrayList<>();
        for (PermissionSeed seed : seeds) {
            boolean isNew = permissionRepository.findByModelAndOperation(seed.model(), seed.operation()).isEmpty();
            Permission permission = findOrCreatePermission(module, seed);
            all.add(permission);
            if (isNew) {
                created.add(permission);
            }
        }
        return new SeededPermissions(all, created);
    }

    // Le da al rol los permisos que todavía no tenga.
    private void grant(Role role, List<Permission> permissions) {
        for (Permission permission : permissions) {
            if (!rolePermissionRepository.existsByRoleIdAndPermissionId(role.getId(), permission.getId())) {
                RolePermission rolePermission = new RolePermission();
                rolePermission.setRole(role);
                rolePermission.setPermission(permission);
                rolePermissionRepository.save(rolePermission);
            }
        }
    }

    private Permission findOrCreatePermission(ModuleType module, PermissionSeed seed) {
        Permission permission = permissionRepository.findByModelAndOperation(seed.model(), seed.operation())
                .orElseGet(() -> {
                    Permission created = new Permission();
                    created.setModule(module);
                    created.setModel(seed.model());
                    created.setOperation(seed.operation());
                    return created;
                });

        // Nuevo o ya existente, el permiso recibe los endpoints que le falten.
        int added = 0;
        for (EndpointSeed endpointSeed : seed.endpoints()) {
            // Si alguien ya registró ese endpoint (en este permiso o en otro), no se duplica.
            if (!permissionEndpointRepository.existsByUrlAndMethod(endpointSeed.url(), endpointSeed.method())) {
                PermissionEndpoint endpoint = new PermissionEndpoint();
                endpoint.setUrl(endpointSeed.url());
                endpoint.setMethod(endpointSeed.method());
                endpoint.setPermission(permission);
                permission.getEndpoints().add(endpoint);
                added++;
            }
        }

        if (permission.getId() != null && added > 0) {
            log.info("Permiso {} · {}: se le agregaron {} endpoints", seed.model(), seed.operation(), added);
        }
        return permissionRepository.save(permission);
    }

    // Si ese correo ya existe, se usa ese usuario tal como está (conserva su contraseña).
    private User findOrCreateAdmin() {
        return userRepository.findByEmail(adminEmail)
                .orElseGet(() -> {
                    User user = new User();
                    user.setName("Administrador");
                    user.setEmail(adminEmail);
                    user.setAuthProvider(AuthProvider.LOCAL);
                    user.setPassword(passwordEncoder.encode(adminPassword));
                    return userRepository.save(user);
                });
    }

    private static PermissionSeed permission(String model, Operation operation, EndpointSeed... endpoints) {
        return new PermissionSeed(model, operation, List.of(endpoints));
    }

    private static EndpointSeed get(String url) {
        return new EndpointSeed(url, HttpMethodType.GET);
    }

    private static EndpointSeed post(String url) {
        return new EndpointSeed(url, HttpMethodType.POST);
    }

    private static EndpointSeed put(String url) {
        return new EndpointSeed(url, HttpMethodType.PUT);
    }

    private static EndpointSeed patch(String url) {
        return new EndpointSeed(url, HttpMethodType.PATCH);
    }

    private static EndpointSeed delete(String url) {
        return new EndpointSeed(url, HttpMethodType.DELETE);
    }

    private record EndpointSeed(String url, HttpMethodType method) {
    }

    private record PermissionSeed(String model, Operation operation, List<EndpointSeed> endpoints) {
    }

    private record SeededPermissions(List<Permission> all, List<Permission> created) {
    }
}
