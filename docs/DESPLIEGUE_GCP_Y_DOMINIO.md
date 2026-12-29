# Guía de Despliegue Global en Google Cloud Run y Dominio Gratuito

Esta guía explica paso a paso cómo publicar el proyecto **Gestion** (Spring Boot 3.5 + Java 25 + MySQL + fotos persistentes) en **Google Cloud Platform (GCP)** sin necesidad de instalar Docker ni `gcloud` en tu computadora.

---

## Arquitectura del despliegue

- **Aplicación web (Global HTTPS):** Google Cloud Run (`us-central1`, Always Free: 2M requests/mes).
- **Fotos adjuntas persistentes:** Bucket de Google Cloud Storage (misma región `us-central1`) montado en `/app/uploads/incidencias` mediante **Cloud Storage FUSE**.
- **Base de datos MySQL (Ruta recomendada — $0/mes permanente):** **TiDB Cloud Serverless (Starter)** compatible con MySQL 8 y TLS, sin tarjeta de crédito. *(También se incluye la alternativa 100% GCP con Cloud SQL for MySQL).*
- **Dominio:** Subdominio HTTPS automático `*.run.app` al instante, más opciones gratuitas (`GitHub Student Pack`, `is-a.dev` / `ClouDNS`) y ruta lista para un `.com` propio con Cloudflare.

---

## Paso 1: Subir tu proyecto limpio a GitHub

1. Crea un repositorio vacío en [GitHub](https://github.com/new) (por ejemplo, `gestion-incidencias`). **Recomendado:** déjalo privado si luego prefieres mantener el código restringido.
2. En PowerShell, dentro de la carpeta del proyecto (`C:\Users\angul\MAVINSON\proyectoFinal\Gestion`), ejecuta:

```powershell
git status
git add .
git commit -m "Preparar proyecto Gestion para despliegue en Google Cloud Run"
git branch -M main
git remote add origin https://github.com/TU_USUARIO/gestion-incidencias.git
git push -u origin main
```

> Verifica que `.env` y `uploads/` **no** aparezcan en `git status` (ya están excluidos en `.gitignore`).

---

## Paso 2: Crear la base de datos MySQL en la nube

### Opción A (Recomendada — $0/mes permanente, sin tarjeta): TiDB Cloud Starter
1. Entra a [tidbcloud.com](https://tidbcloud.com/) y crea una cuenta gratuita.
2. Crea un cluster **Serverless (Starter)** y elige una región cercana a Estados Unidos (`us-east-1` o `us-central1` si aparece en GCP).
3. En la consola del cluster, haz clic en **Connect** → selecciona **Java (JDBC)** y genera una contraseña segura.
4. Crea la base de datos `gestion_incidencias` desde el **SQL Editor** de TiDB Cloud:
   ```sql
   CREATE DATABASE IF NOT EXISTS gestion_incidencias
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;
   ```
5. Toma nota de tus 3 datos de conexión (los usarás en el Paso 4):
   - `SPRING_DATASOURCE_URL`:
     ```text
     jdbc:mysql://<TU_HOST_TIDB>:4000/gestion_incidencias?sslMode=VERIFY_IDENTITY&serverTimezone=America/Bogota&characterEncoding=UTF-8
     ```
   - `SPRING_DATASOURCE_USERNAME`: tu usuario de TiDB (ej. `2abcXYZ.root`)
   - `SPRING_DATASOURCE_PASSWORD`: la contraseña generada

> **Tablas automáticas:** con `JPA_DDL_AUTO=update` (valor por defecto en `application-prod.properties`), Hibernate creará automáticamente las tablas al primer arranque. Si prefieres crearlas manualmente, puedes ejecutar `db/02_esquema.sql` en el SQL Editor (quitando la línea `USE gestion_incidencias;` si ya seleccionaste la base).

### Opción B (Alternativa 100% dentro de GCP): Google Cloud SQL for MySQL
Si prefieres usar los $300 USD de crédito gratuito de 90 días de Google Cloud (luego ~$7–$10 USD/mes):
1. En Google Cloud Console ve a **SQL** → **Crear instancia** → **MySQL** (Edición Enterprise, tipo `db-f1-micro`, región `us-central1`).
2. Crea la base de datos `gestion_incidencias` y un usuario dedicado `gestion_app` con contraseña fuerte.
3. Activa SSL obligatorio y usa como `SPRING_DATASOURCE_URL`:
   ```text
   jdbc:mysql://<IP_PUBLICA_CLOUD_SQL>:3306/gestion_incidencias?sslMode=REQUIRED&serverTimezone=America/Bogota&characterEncoding=UTF-8
   ```

---

## Paso 3: Configurar Google Cloud (sin instalar nada en tu PC)

1. Entra a [console.cloud.google.com](https://console.cloud.google.com/) y crea un proyecto (ej. `gestion-incidencias-prod`).
2. Activa la facturación del proyecto (necesaria para Cloud Run/Storage; puedes crear una **Alerta de Presupuesto** en *Facturación → Presupuestos y alertas* por $1 o $5 USD para total tranquilidad).
3. Abre **Google Cloud Shell** (icono `>_` arriba a la derecha en la consola de GCP). Ya trae `gcloud`, `git` y `docker` preinstalados.
4. En Cloud Shell, define tus variables y activa las APIs necesarias:

```bash
export PROJECT_ID="TU_PROJECT_ID"
export REGION="us-central1"
export SERVICE_NAME="gestion"
export UPLOAD_BUCKET="${PROJECT_ID}-gestion-uploads"

gcloud config set project "$PROJECT_ID"

gcloud services enable \
  run.googleapis.com \
  cloudbuild.googleapis.com \
  artifactregistry.googleapis.com \
  storage.googleapis.com \
  secretmanager.googleapis.com
```

5. Crea el **bucket de Cloud Storage** en la **misma región** (`us-central1`) para que las fotos subidas sean persistentes y el tráfico interno con Cloud Run sea $0:

```bash
gcloud storage buckets create "gs://${UPLOAD_BUCKET}" \
  --location="${REGION}" \
  --uniform-bucket-level-access
```

6. Otorga permiso de lectura/escritura sobre ese bucket a la cuenta de servicio por defecto de Cloud Run:

```bash
PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format="value(projectNumber)")
gcloud storage buckets add-iam-policy-binding "gs://${UPLOAD_BUCKET}" \
  --member="serviceAccount:${PROJECT_NUMBER}-compute@developer.gserviceaccount.com" \
  --role="roles/storage.objectUser"
```

---

## Paso 4: Desplegar en Google Cloud Run

### Método 1 (Más rápido — desde Cloud Shell)
Clona tu repositorio en Cloud Shell y despliega con un solo comando (Cloud Build compilará automáticamente tu `Dockerfile` de Java 25 en la nube):

```bash
git clone https://github.com/TU_USUARIO/gestion-incidencias.git
cd gestion-incidencias

gcloud run deploy "${SERVICE_NAME}" \
  --source . \
  --region "${REGION}" \
  --platform managed \
  --allow-unauthenticated \
  --port 8080 \
  --memory 512Mi \
  --cpu 1 \
  --min-instances 0 \
  --max-instances 3 \
  --add-volume "name=uploads-vol,type=cloud-storage,bucket=${UPLOAD_BUCKET}" \
  --add-volume-mount "volume=uploads-vol,mount-path=/app/uploads/incidencias" \
  --set-env-vars "SPRING_PROFILES_ACTIVE=prod,APP_UPLOAD_DIR=/app/uploads/incidencias,APP_SEED_DEMO=false,APP_BOOTSTRAP_ORG_NAME=Mi Organizacion,APP_BOOTSTRAP_ORG_SECTOR=EDUCACION,APP_BOOTSTRAP_ADMIN_EMAIL=admin@tuproyecto.com" \
  --set-env-vars "SPRING_DATASOURCE_URL=PEGA_TU_URL_JDBC,SPRING_DATASOURCE_USERNAME=PEGA_TU_USUARIO,SPRING_DATASOURCE_PASSWORD=PEGA_TU_CLAVE,APP_BOOTSTRAP_ADMIN_PASSWORD=PEGA_TU_CLAVE_SUPERADMIN"
```

> **Consejo de seguridad (Secret Manager):** una vez validado el despliegue, mueve `SPRING_DATASOURCE_PASSWORD` y `APP_BOOTSTRAP_ADMIN_PASSWORD` a **Secret Manager** desde la pestaña *Editar e implementar nueva revisión → Variables y secretos* en la consola de Cloud Run.
>
> **¿Quieres mostrar el proyecto como demo pública con Hospital Central y Restaurante Sabores?** Cambia `APP_SEED_DEMO=false` por `APP_SEED_DEMO=true`. Esto creará los datos de ejemplo y mostrará los botones de acceso rápido en `/login`.

### Método 2 (Despliegue continuo automático desde GitHub)
El repositorio incluye [cloudbuild.yaml](../cloudbuild.yaml):
1. Crea un repositorio Docker en **Artifact Registry** llamado `gestion-repo` en `us-central1`.
2. En **Cloud Build → Activadores (Triggers)** conecta tu repositorio de GitHub en la rama `main`.
3. Selecciona el archivo `cloudbuild.yaml` y configura la variable de sustitución `_UPLOAD_BUCKET` con el nombre de tu bucket GCS.
4. Cada `git push` compilará y actualizará automáticamente Cloud Run.

---

## Paso 5: Configurar Dominio Gratuito (y futuro dominio propio)

### Etapa 1 — Subdominio gratuito inmediato (`*.run.app`)
Al terminar el Paso 4, Google Cloud Run te entregará una URL global con certificado HTTPS automático, por ejemplo:
```text
https://gestion-xxxxxxxxxx-uc.a.run.app
```
Ya funciona desde cualquier país sin configuración extra.

### Etapa 2 — Dominio o subdominio personalizado gratuito ($0)

Elige una de estas dos opciones compatibles con **Cloud Run Domain Mapping** (requieren registros `TXT` y `CNAME`):

#### Opción 2A: Dominio real gratis por 1 año con GitHub Student Developer Pack (Recomendada para estudiantes)
1. Si tienes correo universitario (`.edu` / `.edu.co`), activa gratis el [GitHub Student Developer Pack](https://education.github.com/pack).
2. Reclama tu dominio gratuito por 1 año (por ejemplo `.me` en Namecheap o `.tech`/`.live`).
3. Conéctalo a **Cloudflare DNS** (plan gratuito) o usa el panel DNS del registrador.

#### Opción 2B: Subdominio gratuito permanente (`is-a.dev` o `ClouDNS`)
- **`is-a.dev`** (`tuproyecto.is-a.dev`): gratuito de por vida mediante un Pull Request en GitHub; soporta `CNAME` y `TXT`.
- **`ClouDNS`** (`tuproyecto.cloudns.nz` / `.cloudns.be`): ofrece zona DNS gratuita con registros `CNAME` y `TXT`.

#### Cómo conectar el dominio/subdominio a Google Cloud Run
1. En Google Cloud Console ve a **Cloud Run → Integraciones / Dominios personalizados (Manage Custom Domains)** → **Agregar asignación (Add Mapping)**.
2. Selecciona el servicio `gestion` y escribe tu dominio/subdominio (ej. `gestion.tuproyecto.me`).
3. Si Google pide verificar propiedad, agrega el registro `TXT` que te muestra en tu proveedor DNS y confirma en Google Search Console.
4. Agrega el registro DNS que te indica Cloud Run:
   - Para subdominio (`gestion.tuproyecto.me` o `www.tuproyecto.me`): registro **`CNAME`** apuntando a `ghs.googlehosted.com.`
   - Para dominio raíz (`tuproyecto.me`): los registros **`A`** y **`AAAA`** que indique la consola de Cloud Run.
5. Espera entre 5 y 20 minutos: Google emitirá y renovará automáticamente el certificado SSL/TLS (HTTPS).

### Etapa 3 — Futuro dominio `.com` propio + Cloudflare (CDN y WAF global)
Cuando quieras usar un dominio propio permanente (`tudominio.com`, ~$10–$12/año en Cloudflare Registrar o Porkbun):
1. Crea una cuenta gratuita en [Cloudflare](https://www.cloudflare.com/) y añade tu dominio.
2. Configura SSL/TLS en modo **Full (strict)**.
3. Apunta el `CNAME` hacia `ghs.googlehosted.com` (primero en modo *DNS Only* gris mientras Google emite el certificado SSL de Cloud Run; una vez activo, puedes activar el proxy naranja de Cloudflare para protección DDoS/WAF global).

---

## Paso 6: Verificación Post-Despliegue

1. **Sonda de salud:** abre `https://TU_URL/actuator/health` → debe responder `{"status":"UP"}`.
2. **Inicio de sesión:** abre `https://TU_URL/login`:
   - Si `APP_SEED_DEMO=false`: confirma que **no** se muestran las cuentas demo y entra con tu `APP_BOOTSTRAP_ADMIN_EMAIL`.
   - Verifica que el candado HTTPS está activo y el login/logout funcionan sin errores de CSRF ni redirecciones a `http://`.
3. **Persistencia de fotos:**
   - Registra una incidencia con una fotografía adjunta y abre el detalle para comprobar que se muestra.
   - Verifica en **Cloud Storage → tu bucket** que el archivo de imagen apareció guardado.
   - Despliega una nueva revisión en Cloud Run y recarga la incidencia: la foto debe seguir cargando sin problemas.

---

## Solución de problemas frecuentes

- **Error de arranque por conexión a MySQL (`Access denied` / `Communications link failure`):** revisa que `SPRING_DATASOURCE_URL` incluya `sslMode=VERIFY_IDENTITY` (TiDB) o `sslMode=REQUIRED` (Cloud SQL) y que las contraseñas con caracteres especiales no hayan sido interpretadas por el shell (usa comillas simples o edítalas desde la consola web de Cloud Run).
- **La app tarda unos segundos en la primera carga:** con `--min-instances 0` (gratis), Cloud Run apaga el contenedor tras inactividad y tarda ~5–12 segundos en despertar en el primer acceso. Es normal en el nivel gratuito; para evitarlo en producción crítica, cambia a `--min-instances 1` (tiene costo mensual).
- **Error `Permission denied` al subir fotos:** verifica que ejecutaste el paso 3.6 otorgando el rol `roles/storage.objectUser` a la cuenta de servicio de Cloud Run sobre el bucket.
