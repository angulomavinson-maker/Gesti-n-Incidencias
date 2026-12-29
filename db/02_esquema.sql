-- ============================================================
-- PASO 2: Esquema Multi-Organización (Plataforma Global Multi-Sector)
-- Compatible con MySQL Server 8.0+ / 9.x / 26.x
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

USE gestion_incidencias;

DROP TABLE IF EXISTS asignacion;
DROP TABLE IF EXISTS historial_estado;
DROP TABLE IF EXISTS incidencia;
DROP TABLE IF EXISTS reporte;
DROP TABLE IF EXISTS tipo_incidencia;
DROP TABLE IF EXISTS ubicacion;
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS area_atencion;
DROP TABLE IF EXISTS rol;
DROP TABLE IF EXISTS organizacion;

CREATE TABLE organizacion (
    id_organizacion INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    sector ENUM('EDUCACION','SALUD','RESTAURANTE','HOTEL','OFICINA','RESIDENCIAL','OTRO') NOT NULL DEFAULT 'OTRO',
    logo_url VARCHAR(255) DEFAULT NULL,
    color_primario VARCHAR(20) DEFAULT '#3b82f6',
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id_organizacion),
    UNIQUE KEY uk_organizacion_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE rol (
    id_rol INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(50) NOT NULL,
    PRIMARY KEY (id_rol),
    UNIQUE KEY uk_rol_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE area_atencion (
    id_area INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255) DEFAULT NULL,
    id_organizacion INT NOT NULL,
    PRIMARY KEY (id_area),
    KEY idx_area_organizacion (id_organizacion),
    CONSTRAINT fk_area_organizacion FOREIGN KEY (id_organizacion) REFERENCES organizacion (id_organizacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE usuario (
    id_usuario INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    documento VARCHAR(20) NOT NULL,
    correo VARCHAR(100) NOT NULL,
    clave_hash VARCHAR(255) NOT NULL,
    estado ENUM('ACTIVO','INACTIVO') NOT NULL DEFAULT 'ACTIVO',
    id_rol INT NOT NULL,
    id_organizacion INT NOT NULL,
    id_area INT DEFAULT NULL,
    PRIMARY KEY (id_usuario),
    UNIQUE KEY uk_usuario_documento (documento),
    UNIQUE KEY uk_usuario_correo (correo),
    KEY idx_usuario_rol (id_rol),
    KEY idx_usuario_organizacion (id_organizacion),
    KEY idx_usuario_area (id_area),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol),
    CONSTRAINT fk_usuario_organizacion FOREIGN KEY (id_organizacion) REFERENCES organizacion (id_organizacion),
    CONSTRAINT fk_usuario_area FOREIGN KEY (id_area) REFERENCES area_atencion (id_area)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tipo_incidencia (
    id_tipo INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    prioridad_base ENUM('BAJA','MEDIA','ALTA','CRITICA') NOT NULL DEFAULT 'MEDIA',
    id_organizacion INT NOT NULL,
    id_area INT DEFAULT NULL,
    PRIMARY KEY (id_tipo),
    KEY idx_tipo_organizacion (id_organizacion),
    KEY idx_tipo_area (id_area),
    CONSTRAINT fk_tipo_organizacion FOREIGN KEY (id_organizacion) REFERENCES organizacion (id_organizacion),
    CONSTRAINT fk_tipo_area FOREIGN KEY (id_area) REFERENCES area_atencion (id_area)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ubicacion (
    id_ubicacion INT NOT NULL AUTO_INCREMENT,
    zona VARCHAR(60) NOT NULL,
    nivel VARCHAR(40) NOT NULL,
    espacio VARCHAR(60) NOT NULL,
    tipo_espacio VARCHAR(60) NOT NULL,
    es_critico BOOLEAN NOT NULL DEFAULT FALSE,
    id_organizacion INT NOT NULL,
    PRIMARY KEY (id_ubicacion),
    KEY idx_ubicacion_organizacion (id_organizacion),
    CONSTRAINT fk_ubicacion_organizacion FOREIGN KEY (id_organizacion) REFERENCES organizacion (id_organizacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE incidencia (
    id_incidencia INT NOT NULL AUTO_INCREMENT,
    descripcion TEXT NOT NULL,
    prioridad ENUM('BAJA','MEDIA','ALTA','CRITICA') NOT NULL,
    estado ENUM('REGISTRADA','ASIGNADA','EN_PROCESO','RESUELTA','CERRADA') NOT NULL DEFAULT 'REGISTRADA',
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre TIMESTAMP NULL DEFAULT NULL,
    id_tipo INT NOT NULL,
    id_ubicacion INT NOT NULL,
    id_reportante INT NOT NULL,
    id_organizacion INT NOT NULL,
    foto_ruta VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (id_incidencia),
    KEY idx_incidencia_tipo (id_tipo),
    KEY idx_incidencia_ubicacion (id_ubicacion),
    KEY idx_incidencia_reportante (id_reportante),
    KEY idx_incidencia_organizacion (id_organizacion),
    CONSTRAINT fk_incidencia_tipo FOREIGN KEY (id_tipo) REFERENCES tipo_incidencia (id_tipo),
    CONSTRAINT fk_incidencia_ubicacion FOREIGN KEY (id_ubicacion) REFERENCES ubicacion (id_ubicacion),
    CONSTRAINT fk_incidencia_reportante FOREIGN KEY (id_reportante) REFERENCES usuario (id_usuario),
    CONSTRAINT fk_incidencia_organizacion FOREIGN KEY (id_organizacion) REFERENCES organizacion (id_organizacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE asignacion (
    id_asignacion INT NOT NULL AUTO_INCREMENT,
    fecha_asignacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    observacion VARCHAR(255) DEFAULT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    id_incidencia INT NOT NULL,
    id_tecnico INT NOT NULL,
    PRIMARY KEY (id_asignacion),
    KEY idx_asignacion_incidencia (id_incidencia),
    KEY idx_asignacion_tecnico (id_tecnico),
    CONSTRAINT fk_asignacion_incidencia FOREIGN KEY (id_incidencia) REFERENCES incidencia (id_incidencia),
    CONSTRAINT fk_asignacion_tecnico FOREIGN KEY (id_tecnico) REFERENCES usuario (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE historial_estado (
    id_historial INT NOT NULL AUTO_INCREMENT,
    estado_anterior ENUM('REGISTRADA','ASIGNADA','EN_PROCESO','RESUELTA','CERRADA') DEFAULT NULL,
    estado_nuevo ENUM('REGISTRADA','ASIGNADA','EN_PROCESO','RESUELTA','CERRADA') NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_incidencia INT NOT NULL,
    id_usuario INT NOT NULL,
    observacion VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (id_historial),
    KEY idx_historial_incidencia (id_incidencia),
    KEY idx_historial_usuario (id_usuario),
    CONSTRAINT fk_historial_incidencia FOREIGN KEY (id_incidencia) REFERENCES incidencia (id_incidencia),
    CONSTRAINT fk_historial_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE reporte (
    id_reporte INT NOT NULL AUTO_INCREMENT,
    tipo VARCHAR(50) NOT NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    id_administrador INT NOT NULL,
    id_organizacion INT NOT NULL,
    PRIMARY KEY (id_reporte),
    KEY idx_reporte_administrador (id_administrador),
    KEY idx_reporte_organizacion (id_organizacion),
    CONSTRAINT fk_reporte_administrador FOREIGN KEY (id_administrador) REFERENCES usuario (id_usuario),
    CONSTRAINT fk_reporte_organizacion FOREIGN KEY (id_organizacion) REFERENCES organizacion (id_organizacion)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
