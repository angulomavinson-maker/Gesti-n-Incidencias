@echo off
chcp 65001 >nul
setlocal
set "BASEDIR=%~dp0"
set "MYSQL=C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe"

if not exist "%MYSQL%" (
    where mysql >nul 2>&1
    if errorlevel 1 (
        echo.
        echo [ERROR] No encontre mysql.exe.
        echo Ajusta la ruta en este archivo ^(variable MYSQL^).
        pause
        exit /b 1
    )
    set "MYSQL=mysql"
)

echo ============================================================
echo  Migracion XAMPP (MariaDB)  ->  MySQL Server 26.10
echo  Base de datos: gestion_incidencias
echo ============================================================
echo.
echo Necesitas la contrasena del usuario root de MySQL Server 26.10
echo (la que definiste en MySQL Configurator).
echo.
set /p "MYSQL_PWD=Contrasena de root: "
echo.

"%MYSQL%" -u root --default-character-set=utf8mb4 -e "SELECT VERSION() AS version;" || goto :error

echo.
echo [1/3] Creando base de datos y usuario gestion_app...
"%MYSQL%" -u root --default-character-set=utf8mb4 < "%BASEDIR%01_crear_bd_y_usuario.sql" || goto :error

echo [2/3] Creando tablas en MySQL 26...
"%MYSQL%" -u root --default-character-set=utf8mb4 < "%BASEDIR%02_esquema.sql" || goto :error

echo [3/3] Importando los datos de XAMPP...
"%MYSQL%" -u root --default-character-set=utf8mb4 < "%BASEDIR%03_datos.sql" || goto :error

echo.
echo Verificando...
"%MYSQL%" -u root --default-character-set=utf8mb4 gestion_incidencias -e "SELECT 'usuarios' AS tabla, COUNT(*) AS filas FROM usuario UNION ALL SELECT 'incidencias', COUNT(*) FROM incidencia UNION ALL SELECT 'asignaciones', COUNT(*) FROM asignacion UNION ALL SELECT 'historial', COUNT(*) FROM historial_estado UNION ALL SELECT 'tipos', COUNT(*) FROM tipo_incidencia UNION ALL SELECT 'ubicaciones', COUNT(*) FROM ubicacion UNION ALL SELECT 'reportes', COUNT(*) FROM reporte;" || goto :error

set "MYSQL_PWD="
echo.
echo ============================================================
echo  Listo. Ya puedes arrancar la aplicacion Spring Boot.
echo  Prueba con el usuario admin@universidad.edu / admin123
echo ============================================================
pause
exit /b 0

:error
set "MYSQL_PWD="
echo.
echo [ERROR] Algo fallo. Revisa el mensaje de arriba.
echo Si dice "Access denied", la contrasena de root es incorrecta.
pause
exit /b 1
