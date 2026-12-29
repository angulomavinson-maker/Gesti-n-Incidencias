-- ============================================
-- Plataforma Global de Gestión de Incidencias (Multi-Organización)
-- Base de datos MySQL
-- ============================================

CREATE DATABASE IF NOT EXISTS gestion_incidencias CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE gestion_incidencias;

-- Tabla: organizacion
CREATE TABLE organizacion (
    id_organizacion INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL UNIQUE,
    sector ENUM('EDUCACION', 'SALUD', 'RESTAURANTE', 'HOTEL', 'OFICINA', 'RESIDENCIAL', 'OTRO') NOT NULL DEFAULT 'OTRO',
    logo_url VARCHAR(255) DEFAULT NULL,
    color_primario VARCHAR(20) DEFAULT '#3b82f6',
    activa BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- Tabla: rol
CREATE TABLE rol (
    id_rol INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- Tabla: area_atencion
CREATE TABLE area_atencion (
    id_area INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255) DEFAULT NULL,
    id_organizacion INT NOT NULL,
    FOREIGN KEY (id_organizacion) REFERENCES organizacion(id_organizacion)
) ENGINE=InnoDB;

-- Tabla: usuario
CREATE TABLE usuario (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    documento VARCHAR(20) NOT NULL UNIQUE,
    correo VARCHAR(100) NOT NULL UNIQUE,
    clave_hash VARCHAR(255) NOT NULL,
    estado ENUM('ACTIVO', 'INACTIVO') NOT NULL DEFAULT 'ACTIVO',
    id_rol INT NOT NULL,
    id_organizacion INT NOT NULL,
    id_area INT DEFAULT NULL,
    FOREIGN KEY (id_rol) REFERENCES rol(id_rol),
    FOREIGN KEY (id_organizacion) REFERENCES organizacion(id_organizacion),
    FOREIGN KEY (id_area) REFERENCES area_atencion(id_area)
) ENGINE=InnoDB;

-- Tabla: tipo_incidencia
CREATE TABLE tipo_incidencia (
    id_tipo INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    prioridad_base ENUM('BAJA', 'MEDIA', 'ALTA', 'CRITICA') NOT NULL DEFAULT 'MEDIA',
    id_organizacion INT NOT NULL,
    id_area INT DEFAULT NULL,
    FOREIGN KEY (id_organizacion) REFERENCES organizacion(id_organizacion),
    FOREIGN KEY (id_area) REFERENCES area_atencion(id_area)
) ENGINE=InnoDB;

-- Tabla: ubicacion
CREATE TABLE ubicacion (
    id_ubicacion INT AUTO_INCREMENT PRIMARY KEY,
    zona VARCHAR(60) NOT NULL,
    nivel VARCHAR(40) NOT NULL,
    espacio VARCHAR(60) NOT NULL,
    tipo_espacio VARCHAR(60) NOT NULL,
    es_critico BOOLEAN NOT NULL DEFAULT FALSE,
    id_organizacion INT NOT NULL,
    FOREIGN KEY (id_organizacion) REFERENCES organizacion(id_organizacion)
) ENGINE=InnoDB;

-- Tabla: incidencia
CREATE TABLE incidencia (
    id_incidencia INT AUTO_INCREMENT PRIMARY KEY,
    descripcion TEXT NOT NULL,
    prioridad ENUM('BAJA', 'MEDIA', 'ALTA', 'CRITICA') NOT NULL,
    estado ENUM('REGISTRADA', 'ASIGNADA', 'EN_PROCESO', 'RESUELTA', 'CERRADA') NOT NULL DEFAULT 'REGISTRADA',
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre TIMESTAMP NULL DEFAULT NULL,
    foto_ruta VARCHAR(255) DEFAULT NULL,
    id_tipo INT NOT NULL,
    id_ubicacion INT NOT NULL,
    id_reportante INT NOT NULL,
    id_organizacion INT NOT NULL,
    FOREIGN KEY (id_tipo) REFERENCES tipo_incidencia(id_tipo),
    FOREIGN KEY (id_ubicacion) REFERENCES ubicacion(id_ubicacion),
    FOREIGN KEY (id_reportante) REFERENCES usuario(id_usuario),
    FOREIGN KEY (id_organizacion) REFERENCES organizacion(id_organizacion)
) ENGINE=InnoDB;

-- Tabla: asignacion
CREATE TABLE asignacion (
    id_asignacion INT AUTO_INCREMENT PRIMARY KEY,
    fecha_asignacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    observacion VARCHAR(255) DEFAULT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    id_incidencia INT NOT NULL,
    id_tecnico INT NOT NULL,
    FOREIGN KEY (id_incidencia) REFERENCES incidencia(id_incidencia),
    FOREIGN KEY (id_tecnico) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB;

-- Tabla: historial_estado
CREATE TABLE historial_estado (
    id_historial INT AUTO_INCREMENT PRIMARY KEY,
    estado_anterior ENUM('REGISTRADA', 'ASIGNADA', 'EN_PROCESO', 'RESUELTA', 'CERRADA') DEFAULT NULL,
    estado_nuevo ENUM('REGISTRADA', 'ASIGNADA', 'EN_PROCESO', 'RESUELTA', 'CERRADA') NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    observacion VARCHAR(255) DEFAULT NULL,
    id_incidencia INT NOT NULL,
    id_usuario INT NOT NULL,
    FOREIGN KEY (id_incidencia) REFERENCES incidencia(id_incidencia),
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB;

-- Tabla: reporte
CREATE TABLE reporte (
    id_reporte INT AUTO_INCREMENT PRIMARY KEY,
    tipo VARCHAR(50) NOT NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    id_administrador INT NOT NULL,
    id_organizacion INT NOT NULL,
    FOREIGN KEY (id_administrador) REFERENCES usuario(id_usuario),
    FOREIGN KEY (id_organizacion) REFERENCES organizacion(id_organizacion)
) ENGINE=InnoDB;
