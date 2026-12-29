-- ============================================================
-- PASO 1: Crear la base de datos y el usuario de la aplicación
-- Ejecutar UNA sola vez, conectado como root en MySQL Server 26.10
--
--   mysql -u root -p < 01_crear_bd_y_usuario.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS gestion_incidencias
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

-- Usuario dedicado para la app (mejor que usar root).
-- Se crea para 'localhost' y para '127.0.0.1' porque JDBC conecta por TCP.
CREATE USER IF NOT EXISTS 'gestion_app'@'localhost' IDENTIFIED BY 'Gestion2026*';
CREATE USER IF NOT EXISTS 'gestion_app'@'127.0.0.1' IDENTIFIED BY 'Gestion2026*';

-- Si el usuario ya existía con otra contraseña, la dejamos en la que usa la app.
ALTER USER 'gestion_app'@'localhost' IDENTIFIED BY 'Gestion2026*';
ALTER USER 'gestion_app'@'127.0.0.1' IDENTIFIED BY 'Gestion2026*';

GRANT ALL PRIVILEGES ON gestion_incidencias.* TO 'gestion_app'@'localhost';
GRANT ALL PRIVILEGES ON gestion_incidencias.* TO 'gestion_app'@'127.0.0.1';

FLUSH PRIVILEGES;
