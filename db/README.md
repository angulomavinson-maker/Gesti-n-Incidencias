# Migración XAMPP (MariaDB) → MySQL Server 26.10 (Oracle)

Estado de esta migración: **datos ya exportados** desde
`C:\xampp\mysql\data\gestion_incidencias` (MariaDB 10.11.16) y
**script validado** contra una instancia limpia de MySQL 26.10.0.

## Qué hay en esta carpeta

| Archivo | Para qué sirve |
|---|---|
| `01_crear_bd_y_usuario.sql` | Crea la base `gestion_incidencias` y el usuario `gestion_app`. |
| `02_esquema.sql` | Crea las 8 tablas (esquema equivalente, sintaxis MySQL 8+/26). |
| `03_datos.sql` | Inserta los 4 usuarios, 5 incidencias, 4 asignaciones, 19 historial, 9 tipos, 6 ubicaciones. |
| `migrar.bat` | Ejecuta los 3 pasos anteriores de una vez. Solo pide la contraseña de `root`. |

## Antes de empezar

1. Termina el **MySQL Configurator** de MySQL Server 26.10 y deja el servicio
   `MySQL2610` corriendo en el puerto **3306**.
2. **No arranques MySQL desde XAMPP**: ese es el MariaDB viejo y choca con el 3306.
   Los datos ya quedaron respaldados en `03_datos.sql`.
3. De la app no hay que tocar código Java: solo cambió
   `src/main/resources/application.properties`.
4. **Ojo**: `02_esquema.sql` hace `DROP TABLE` de las 8 tablas. Es seguro
   ejecutarlo ahora (la base está vacía), pero si más adelante repites la
   migración borrará lo que hayas registrado en MySQL. Para reejecutar solo los
   datos, usa `03_datos.sql` sobre una base vacía.

## Pasos

### Opción A (fácil): doble clic en `migrar.bat`
Escribe la contraseña de `root` cuando la pida. Al final muestra el conteo de filas.

### Opción B: manual (cmd, no PowerShell)
```cmd
cd "C:\Users\angul\OneDrive\Desktop\MARLONG\Tercer Semestre\Programacion II\PROYEC JAVA 2\proyectoFinal\Gestion\db"

set "MYSQL=C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe"

"%MYSQL%" -u root -p < 01_crear_bd_y_usuario.sql
"%MYSQL%" -u root -p < 02_esquema.sql
"%MYSQL%" -u root -p < 03_datos.sql
```

> En PowerShell `<` no funciona para redirigir; usa `cmd` o
> `Get-Content .\02_esquema.sql | & "C:\Program Files\...\mysql.exe" -u root -p`.

### Opción C: desde WSL
```bash
cd "/mnt/c/Users/angul/OneDrive/Desktop/MARLONG/Tercer Semestre/Programacion II/PROYEC JAVA 2/proyectoFinal/Gestion/db"
M="/mnt/c/Program Files/MySQL/MySQL Server 26.10/bin/mysql.exe"
"$M" -u root -p -h 127.0.0.1 -P 3306 < 01_crear_bd_y_usuario.sql
"$M" -u root -p -h 127.0.0.1 -P 3306 < 02_esquema.sql
"$M" -u root -p -h 127.0.0.1 -P 3306 < 03_datos.sql
```

## Verificación

```cmd
"C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe" -u root -p gestion_incidencias -e "SHOW TABLES; SELECT COUNT(*) FROM incidencia;"
```

Esperado: 8 tablas y **5** incidencias.

También puedes probar el usuario de la app:
```cmd
"C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe" -u gestion_app -pGestion2026* -h 127.0.0.1 gestion_incidencias -e "SELECT id_incidencia, estado FROM incidencia;"
```

## Arrancar la app

```cmd
mvnw.cmd spring-boot:run
```
o desde VS Code / IntelliJ ejecutando `GestionApplication`.

Login de prueba: `admin@universidad.edu` / `admin123`

## Credenciales nuevas (application.properties)

```
URL      jdbc:mysql://localhost:3306/gestion_incidencias?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Bogota&characterEncoding=UTF-8
usuario  gestion_app
clave    Gestion2026*
```

Para cambiarlas: edita `01_crear_bd_y_usuario.sql` (usuario/clave),
`application.properties` y vuelve a ejecutar el paso 1.

## Notas

- **Fotos**: la BD solo guarda el nombre (`foto_ruta`). Los archivos siguen en
  `uploads/incidencias/` del proyecto, no hay que migrarlos.
- **`schema.sql`** quedó obsoleto (era para MariaDB y le falta la columna
  `historial_estado.observacion`). No se usa porque
  `spring.sql.init.mode=never`; el esquema real lo maneja Hibernate/estos scripts.
- **Rollback**: los datos originales siguen intactos en
  `C:\xampp\mysql\data\gestion_incidencias`. Si algo sale mal, basta con volver
  a arrancar el MySQL de XAMPP (deteniendo antes el servicio `MySQL2610`).
- Si más adelante quieres dejar de usar XAMPP, puedes desinstalarlo, pero
  **solo después** de confirmar que la app funciona con MySQL 26.
