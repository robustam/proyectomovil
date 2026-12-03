-- =====================================================================
-- Red Patrimonial · Creación de bases de datos MySQL 8
-- Patrón "una base por microservicio": cada servicio es dueño de sus datos.
-- Ejecútalo una sola vez en tu MySQL local (ver README).
--   mysql -u root -p < database/00_crear_bases.sql
-- =====================================================================
CREATE DATABASE IF NOT EXISTS red_usuarios CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS red_nodos    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS red_eventos  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS red_rutas    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS red_avisos   CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Usuario de la aplicación con permisos SOLO sobre sus bases (no usa root).
-- Cambia la clave en producción (variable DB_CLAVE de los microservicios).
CREATE USER IF NOT EXISTS 'red_patrimonial'@'%' IDENTIFIED BY 'red_patrimonial_2026';
GRANT ALL PRIVILEGES ON red_usuarios.* TO 'red_patrimonial'@'%';
GRANT ALL PRIVILEGES ON red_nodos.*    TO 'red_patrimonial'@'%';
GRANT ALL PRIVILEGES ON red_eventos.*  TO 'red_patrimonial'@'%';
GRANT ALL PRIVILEGES ON red_rutas.*    TO 'red_patrimonial'@'%';
GRANT ALL PRIVILEGES ON red_avisos.*   TO 'red_patrimonial'@'%';
FLUSH PRIVILEGES;
