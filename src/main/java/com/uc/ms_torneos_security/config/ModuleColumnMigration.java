package com.uc.ms_torneos_security.config;

import com.uc.ms_torneos_security.entity.ModuleType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

// En MySQL la columna permissions.module es un ENUM con los módulos que existían cuando se creó la
// tabla, y Hibernate (ddl-auto=update) no la vuelve a modificar. Cuando ModuleType gana un módulo (por
// ejemplo COMUNICACION, de la HU-GH-01), las bases que ya existían no lo aceptarían y el seeder fallaría.
// Esto corre antes que DatabaseSeeder y, solo si falta algún módulo, rehace el ENUM con todos.
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class ModuleColumnMigration implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        List<String> types = jdbcTemplate.queryForList("""
                SELECT COLUMN_TYPE FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'permissions' AND COLUMN_NAME = 'module'
                """, String.class);
        // Si no es un ENUM (otra base u otra versión de Hibernate), no hay nada que arreglar.
        if (types.isEmpty() || !types.get(0).toLowerCase().startsWith("enum(")) {
            return;
        }
        String current = types.get(0);
        List<String> missing = Arrays.stream(ModuleType.values())
                .map(Enum::name)
                .filter(module -> !current.contains("'" + module + "'"))
                .toList();
        if (missing.isEmpty()) {
            return;
        }
        String values = Arrays.stream(ModuleType.values())
                .map(module -> "'" + module.name() + "'")
                .collect(Collectors.joining(","));
        jdbcTemplate.execute("ALTER TABLE permissions MODIFY COLUMN module ENUM(" + values + ") NOT NULL");
        log.info("Columna permissions.module: se agregaron los módulos {}", missing);
    }
}
