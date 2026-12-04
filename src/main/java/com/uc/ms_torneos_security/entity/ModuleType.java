package com.uc.ms_torneos_security.entity;

// El orden de declaración es el orden en que aparecen los módulos en la matriz.
// La columna permissions.module guarda el nombre con máximo 20 caracteres (GESTION_COMPETENCIAS
// tiene justo 20). En MySQL esa columna es un ENUM: en una base que ya existía, un módulo nuevo
// hay que agregarlo con ALTER TABLE (Hibernate no modifica columnas que ya existen). Eso lo hace solo
// ModuleColumnMigration al arrancar.
public enum ModuleType {
    ADMINISTRACION,
    GESTION_DEPORTIVA,
    GESTION_COMPETENCIAS,
    GESTION_ESCENARIOS,
    COMERCIAL,
    INFRAESTRUCTURA,
    REPORTES,
    // HU-GH-01: chat entre hinchas y jugadores.
    COMUNICACION
}
