-- ============================================================
-- DIAGNÓSTICO (opcional): ejecutar como root en MySQL 26.10
--   mysql -u root -p < 00_diagnostico.sql
-- Sirve para ver si la migración quedó aplicada.
-- ============================================================

SELECT VERSION() AS version, @@port AS puerto, @@datadir AS datadir;

SELECT schema_name AS base_de_datos
FROM information_schema.schemata
WHERE schema_name = 'gestion_incidencias';

SELECT user, host, plugin
FROM mysql.user
WHERE user IN ('gestion_app', 'root');

SHOW GRANTS FOR 'gestion_app'@'localhost';

SELECT table_name, table_rows
FROM information_schema.tables
WHERE table_schema = 'gestion_incidencias'
ORDER BY table_name;
