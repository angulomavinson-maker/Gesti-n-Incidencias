-- ============================================================
-- PASO 3: Datos de demostración Multi-Organización (Multi-Sector)
-- Organizaciones de ejemplo:
--   1. Hospital Central (Sector: SALUD)
--   2. Restaurante Sabores (Sector: RESTAURANTE)
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

USE gestion_incidencias;

-- 1. Organizaciones
INSERT INTO organizacion (id_organizacion, nombre, sector, logo_url, color_primario, activa) VALUES
(1, 'Hospital Central', 'SALUD', NULL, '#0ea5e9', TRUE),
(2, 'Restaurante Sabores', 'RESTAURANTE', NULL, '#f59e0b', TRUE);

-- 2. Roles globales neutros
INSERT INTO rol (id_rol, nombre) VALUES
(1, 'REPORTANTE'),
(2, 'TECNICO'),
(3, 'ADMINISTRADOR'),
(4, 'SUPER_ADMIN');

-- 3. Áreas de Atención por Organización
INSERT INTO area_atencion (id_area, nombre, descripcion, id_organizacion) VALUES
(1, 'Equipos Médicos', 'Soporte biomédico y monitores clínicos', 1),
(2, 'Infraestructura Hospitalaria', 'Gases medicinales, electricidad y climatización', 1),
(3, 'Sistemas TI', 'Redes clínicas e historia clínica electrónica', 1),
(4, 'Refrigeración y Gas', 'Cuartos fríos, congeladores y redes de gas', 2),
(5, 'Mantenimiento Cocina', 'Estufas, hornos y extractores industriales', 2),
(6, 'Salón y Servicio', 'Iluminación, mobiliario y climatización de comedor', 2);

-- 4. Usuarios (DataLoader reemplaza los hashes dummy por BCrypt real al iniciar)
INSERT INTO usuario (id_usuario, nombre, documento, correo, clave_hash, estado, id_rol, id_organizacion, id_area) VALUES
(1, 'Super Administrador Global', '9000000000', 'superadmin@plataforma.com', '$2a$10$dummy.hash.super123', 'ACTIVO', 4, 1, NULL),
(2, 'Admin Hospital Central', '1000000001', 'admin@hospital.org', '$2a$10$Vkflg.HGbPSe.WB2aED6Lurwu69V0Fx0Q/u5XhHIZ7m9vxIk7r1k.', 'ACTIVO', 3, 1, NULL),
(3, 'Ing. Biomédico Andrés López', '1000000002', 'tecnico@hospital.org', '$2a$10$DB7JjODAszkS6eG8wy1L5e1cezg/qhvOYM0g4li5lugrjVNb2cMH6', 'ACTIVO', 2, 1, 1),
(4, 'Dra. Laura Méndez', '1000000003', 'reportante@hospital.org', '$2a$10$dummy.hash.reportante123', 'ACTIVO', 1, 1, NULL),
(5, 'Admin Restaurante Sabores', '2000000001', 'admin@restaurante.com', '$2a$10$Vkflg.HGbPSe.WB2aED6Lurwu69V0Fx0Q/u5XhHIZ7m9vxIk7r1k.', 'ACTIVO', 3, 2, NULL),
(6, 'Técnico Refrigeración Diego Pérez', '2000000002', 'tecnico@restaurante.com', '$2a$10$DB7JjODAszkS6eG8wy1L5e1cezg/qhvOYM0g4li5lugrjVNb2cMH6', 'ACTIVO', 2, 2, 4),
(7, 'Chef Carlos Ruiz', '2000000003', 'reportante@restaurante.com', '$2a$10$dummy.hash.reportante123', 'ACTIVO', 1, 2, NULL);

-- 5. Tipos de Incidencia por Organización
INSERT INTO tipo_incidencia (id_tipo, nombre, prioridad_base, id_organizacion, id_area) VALUES
-- Hospital Central
(1, 'Falla monitor vital', 'ALTA', 1, 1),
(2, 'Fuga de oxígeno medicinal', 'CRITICA', 1, 2),
(3, 'Falla red historia clínica', 'ALTA', 1, 3),
(4, 'Mantenimiento mobiliario clínico', 'BAJA', 1, 2),
-- Restaurante Sabores
(5, 'Fuga de gas', 'CRITICA', 2, 4),
(6, 'Falla de refrigeración', 'ALTA', 2, 4),
(7, 'Equipo de cocina averiado', 'MEDIA', 2, 5),
(8, 'Iluminación / mobiliario salón', 'BAJA', 2, 6);

-- 6. Ubicaciones por Organización (zona, nivel, espacio, tipo_espacio, es_critico)
INSERT INTO ubicacion (id_ubicacion, zona, nivel, espacio, tipo_espacio, es_critico, id_organizacion) VALUES
-- Hospital Central
(1, 'Pabellón Norte', 'Piso 3', 'UCI Adultos', 'Área Médica Crítica', TRUE, 1),
(2, 'Pabellón Norte', 'Piso 2', 'Quirófano 2', 'Sala Quirúrgica', TRUE, 1),
(3, 'Torre Consultorios', 'Piso 1', 'Consultorio 104', 'Consulta Externa', FALSE, 1),
(4, 'Pabellón Sur', 'Sótano 1', 'Farmacia Central', 'Almacenamiento Clínico', FALSE, 1),
-- Restaurante Sabores
(5, 'Cocina Principal', 'Piso 1', 'Estación Caliente', 'Cocina Industrial', TRUE, 2),
(6, 'Zona Almacén', 'Sótano 1', 'Cuarto Frío 1', 'Refrigeración', TRUE, 2),
(7, 'Salón Principal', 'Piso 1', 'Mesa 12', 'Comedor', FALSE, 2),
(8, 'Terraza', 'Mezzanine', 'Barra Exterior', 'Área de Servicio', FALSE, 2);

-- 7. Incidencias de ejemplo separadas por Organización
INSERT INTO incidencia (id_incidencia, descripcion, prioridad, estado, fecha_registro, fecha_cierre, id_tipo, id_ubicacion, id_reportante, id_organizacion, foto_ruta) VALUES
-- Hospital Central (org 1)
(1, 'Monitor multiparámetro sin señal de saturación en cama 4', 'CRITICA', 'EN_PROCESO', '2026-12-20 08:15:00', NULL, 1, 1, 4, 1, NULL),
(2, 'Lámpara quirúrgica auxiliar con parpadeo intermitente', 'CRITICA', 'REGISTRADA', '2026-12-22 10:30:00', NULL, 1, 2, 4, 1, NULL),
(3, 'Ajuste de silla reclinable en sala de consulta', 'BAJA', 'RESUELTA', '2026-12-18 14:00:00', NULL, 4, 3, 4, 1, NULL),
-- Restaurante Sabores (org 2)
(4, 'Temperatura del cuarto frío subió a 9 grados centígrados', 'CRITICA', 'ASIGNADA', '2026-12-21 09:00:00', NULL, 6, 6, 7, 2, NULL),
(5, 'Olor a gas en válvula secundaria de la estufa principal', 'CRITICA', 'REGISTRADA', '2026-12-23 11:45:00', NULL, 5, 5, 7, 2, NULL),
(6, 'Luminaria colgante apagada sobre comedor', 'BAJA', 'CERRADA', '2026-12-15 18:20:00', '2026-12-16 12:00:00', 8, 7, 7, 2, NULL);

-- 8. Asignaciones
INSERT INTO asignacion (id_asignacion, fecha_asignacion, observacion, activa, id_incidencia, id_tecnico) VALUES
(1, '2026-12-20 08:25:00', 'Atención prioritaria en UCI', TRUE, 1, 3),
(2, '2026-12-18 14:30:00', 'Revisión general de mobiliario', TRUE, 3, 3),
(3, '2026-12-21 09:10:00', 'Revisar compresor y sellos de puerta', TRUE, 4, 6),
(4, '2026-12-15 18:40:00', 'Cambio de bombilla LED', TRUE, 6, 6);

-- 9. Historial de Estados
INSERT INTO historial_estado (id_historial, estado_anterior, estado_nuevo, fecha, id_incidencia, id_usuario, observacion) VALUES
(1, NULL, 'REGISTRADA', '2026-12-20 08:15:00', 1, 4, 'Incidencia registrada'),
(2, 'REGISTRADA', 'ASIGNADA', '2026-12-20 08:25:00', 1, 2, 'Asignada a Ing. Biomédico Andrés López - Atención prioritaria en UCI'),
(3, 'ASIGNADA', 'EN_PROCESO', '2026-12-20 08:40:00', 1, 3, 'Verificando módulo de sensores SpO2'),
(4, NULL, 'REGISTRADA', '2026-12-22 10:30:00', 2, 4, 'Incidencia registrada'),
(5, NULL, 'REGISTRADA', '2026-12-18 14:00:00', 3, 4, 'Incidencia registrada'),
(6, 'REGISTRADA', 'ASIGNADA', '2026-12-18 14:30:00', 3, 2, 'Asignada a Ing. Biomédico Andrés López'),
(7, 'ASIGNADA', 'EN_PROCESO', '2026-12-18 15:00:00', 3, 3, 'Ajustando mecanismo'),
(8, 'EN_PROCESO', 'RESUELTA', '2026-12-18 16:00:00', 3, 3, 'Silla ajustada y probada'),
(9, NULL, 'REGISTRADA', '2026-12-21 09:00:00', 4, 7, 'Incidencia registrada'),
(10, 'REGISTRADA', 'ASIGNADA', '2026-12-21 09:10:00', 4, 5, 'Asignada a Técnico Refrigeración Diego Pérez - Revisar compresor y sellos de puerta'),
(11, NULL, 'REGISTRADA', '2026-12-23 11:45:00', 5, 7, 'Incidencia registrada'),
(12, NULL, 'REGISTRADA', '2026-12-15 18:20:00', 6, 7, 'Incidencia registrada'),
(13, 'REGISTRADA', 'ASIGNADA', '2026-12-15 18:40:00', 6, 5, 'Asignada a Técnico Refrigeración Diego Pérez'),
(14, 'ASIGNADA', 'EN_PROCESO', '2026-12-16 09:00:00', 6, 6, 'Reemplazando bombilla'),
(15, 'EN_PROCESO', 'RESUELTA', '2026-12-16 09:30:00', 6, 6, 'Luminaria operativa'),
(16, 'RESUELTA', 'CERRADA', '2026-12-16 12:00:00', 6, 5, 'Incidencia cerrada por administración');

SET FOREIGN_KEY_CHECKS = 1;
