# Despliegue

Cómo está desplegado el entorno de **staging** y cómo repetirlo en **producción**, con los mismos servicios o con
Fly.io. La configuración es solo por variables de entorno: el código no tiene nada exclusivo de Render.

Los puntos marcados con **[Pendiente A2]** se completan con los datos definitivos del despliegue en Render.

## Arquitectura de staging

```mermaid
flowchart LR
    app["App móvil<br/>(Android / iOS)"]
    cron["cron-job.org<br/>ping cada 10 min"]

    subgraph render["Render · Virginia (US East)"]
        api["API Spring Boot<br/>(Dockerfile del repo)"]
    end

    subgraph supabase["Supabase · us-east-1"]
        pooler["Supavisor<br/>session pooler :5432"]
        db[("PostgreSQL 17<br/>orquidea-staging")]
        pooler --> db
    end

    subgraph cloudflare["Cloudflare R2"]
        bucket[("bucket<br/>orquidea-staging")]
        publico["Acceso público<br/>r2.dev / subdominio"]
        publico --> bucket
    end

    resend["Resend<br/>(API key compartida)"]

    app -- "HTTPS /api" --> api
    app -- "GET fotos" --> publico
    cron -- "GET /actuator/health" --> api
    api -- "JDBC + SSL (IPv4)" --> pooler
    api -- "API S3: subir / borrar" --> bucket
    api -- "HTTPS: correos" --> resend
```

- La API guarda en la base de datos la **clave** de cada foto, no la URL. La URL se arma con `STORAGE_URL_PUBLICA`,
  así que cambiar de dominio o de proveedor no requiere migrar datos.
- La app descarga las fotos directamente de R2: no pasan por la API.
- El ping de cron-job.org evita que Render apague la instancia gratuita. Como `/actuator/health` consulta la base de
  datos, también evita que Supabase pause el proyecto por inactividad.

| Servicio | Staging |
|---|---|
| API | **[Pendiente A2]** `https://<servicio>.onrender.com`, plan **[Pendiente A2]** |
| Base de datos | Supabase, proyecto `orquidea-staging`, región `us-east-1`, plan Free |
| Fotos | Cloudflare R2, bucket `orquidea-staging`, URL pública r2.dev (temporal) |
| Correo | Resend, la misma API key que producción |

## Variables de entorno

En la nube se configuran en el panel del servicio (Render) o con `fly secrets set` (Fly.io). En local se leen del
`.env` (ver `.env.example`).

| Variable | Para qué sirve | Ejemplo | Secreta | Staging | Producción |
|---|---|---|---|---|---|
| `PORT` | Puerto HTTP de la API | `8080` | No | Lo pone Render | `8080` (en `fly.toml`) |
| `POSTGRES_URL` | URL JDBC de la base de datos | `jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require` | No* | Session pooler de Supabase | Session pooler, o conexión directa en Fly.io |
| `POSTGRES_USER` | Usuario de la base de datos | `postgres.<project-ref>` | No | `postgres.<project-ref>` | El del proyecto de producción |
| `POSTGRES_PASSWORD` | Contraseña de la base de datos | — | **Sí** | La del proyecto de staging | Nueva, del proyecto de producción |
| `POSTGRES_POOL_MAXIMO` | Conexiones simultáneas de la API a PostgreSQL | `10` | No | `5` | `5` en el plan Free de Supabase; más si el plan lo permite |
| `JWT_SECRETO` | Firma de los tokens de sesión (mínimo 32 caracteres) | `openssl rand -base64 48` | **Sí** | Uno propio | Uno nuevo, distinto al de staging |
| `JWT_EXPIRACION` | Vigencia de la sesión | `8h` | No | `8h` | `8h` |
| `SUPERADMIN_NOMBRE` | Nombre del primer superadministrador | `Super` | No | Libre | El del responsable del comité |
| `SUPERADMIN_APELLIDO` | Apellido del primer superadministrador | `Administrador` | No | Libre | El del responsable del comité |
| `SUPERADMIN_CORREO` | Correo del primer superadministrador | `admin@ejemplo.com` | No | Un correo del equipo | Un correo real del comité |
| `SUPERADMIN_CONTRASENA` | Contraseña del primer superadministrador | — | **Sí** | Una propia | Una nueva, que se cambia tras el primer ingreso |
| `ADMINISTRADORES_LIMITE` | Máximo de administradores (HU-4) | `3` | No | `3` | `3` |
| `CORS_ORIGENES_PERMITIDOS` | Orígenes web que pueden llamar a la API desde un navegador | `https://admin.ejemplo.com` | No | Sin configurar, salvo que haya frontend web | La URL del frontend web, si existe |
| `STORAGE_ENDPOINT` | API S3 de R2 | `https://<account-id>.r2.cloudflarestorage.com` | No | El de la cuenta | El de la cuenta |
| `STORAGE_REGION` | Región S3 | `auto` | No | `auto` | `auto` |
| `STORAGE_ACCESS_KEY` | Access key del token de R2 | — | **Sí** | Token limitado a `orquidea-staging` | Token propio, limitado al bucket de producción |
| `STORAGE_SECRET_KEY` | Secret del token de R2 | — | **Sí** | Ídem | Ídem |
| `STORAGE_BUCKET` | Bucket de las fotos | `orquidea-staging` | No | `orquidea-staging` | `orquidea` |
| `STORAGE_URL_PUBLICA` | Base de las URLs de las fotos (sin el nombre del bucket) | `https://fotos.ejemplo.com` | No | `https://pub-<id>.r2.dev` (temporal) | Subdominio propio |
| `STORAGE_CREAR_BUCKET` | Si la API crea el bucket al arrancar (solo para RustFS local) | `false` | No | `false` | `false` |
| `STORAGE_IMAGEN_ANCHO_MAXIMO` | Ancho de las fotos guardadas, en px | `1600` | No | `1600` | `1600` |
| `STORAGE_IMAGEN_ANCHO_MINIATURA` | Ancho de las miniaturas, en px | `480` | No | `480` | `480` |
| `STORAGE_IMAGEN_CALIDAD_JPEG` | Calidad JPEG, de 0 a 1 | `0.85` | No | `0.85` | `0.85` |
| `STORAGE_IMAGEN_MEGAPIXELES_MAXIMOS` | Resolución máxima aceptada | `50` | No | **[Pendiente A2]** (ver [memoria](#memoria-con-fotos-grandes-en-instancias-de-512-mb)) | `50` con 1 GB o más |
| `STORAGE_IMAGEN_PROCESAMIENTOS_SIMULTANEOS` | Fotos que se procesan a la vez | `2` | No | **[Pendiente A2]**, se recomienda `1` | `2` con 1 GB o más |
| `STORAGE_REPROCESAR_FOTOS` | Reprocesamiento único de fotos antiguas: `no`, `simular` o `aplicar` | `no` | No | `no` | `no` (ver [problemas conocidos](#storage_reprocesar_fotos-debe-volver-a-no)) |
| `RESEND_API_KEY` | API key de Resend. Sin ella los correos solo se escriben en el log | `re_...` | **Sí** | La de producción | La de producción |
| `MAIL_REMITENTE` | Remitente de los correos, de un dominio verificado en Resend | `Humedal La Orquídea <no-responder@ejemplo.com>` | No | Con "(staging)" en el nombre | Sin sufijo |
| `SWAGGER_HABILITADO` | Publica Swagger UI y `/v3/api-docs` | `true` | No | `true` | **`false`** |

\* La URL no tiene credenciales, pero conviene no publicarla.

Solo para desarrollo local, no se configuran en la nube: `PUERTO_API`, `POSTGRES_DB`, `POSTGRES_PUERTO`
(`POSTGRES_URL` las reemplaza), `PGADMIN_CORREO`, `PGADMIN_CONTRASENA` y `SPRING_DOCKER_COMPOSE_ENABLED`. Esta
última, puesta en `false`, sirve para correr la API desde el IDE contra Supabase y R2 sin que Spring levante y use el
PostgreSQL de Docker.

## Crear los servicios

El orden importa: la base de datos y el almacenamiento primero, la API al final, cuando ya tenga todas sus variables.

### 1. Supabase

1. En [supabase.com](https://supabase.com), dentro de la organización del equipo: **New project**.
   - **Name:** `orquidea-staging` (o `orquidea` para producción).
   - **Database password:** generarla y guardarla de inmediato; no se puede volver a ver, solo cambiar.
   - **Region:** elegir una específica con **Need a specific region?**: **East US (North Virginia)**, `us-east-1`.
     Debe coincidir con la región de la API. No se puede cambiar después.
   - **Enable Data API:** desmarcado (ver [seguridad](#seguridad-de-la-base-de-datos)).
   - **Enable RLS on new tables automatically:** no hace falta; lo hace la migración V19.
   - **Postgres Type:** Postgres (no OrioleDB).
2. Cuando el proyecto esté en *Healthy*: **Connect → Session pooler**. De ahí salen el host, el puerto `5432` y el
   usuario `postgres.<project-ref>`. Con eso:
   `POSTGRES_URL=jdbc:postgresql://<host>:5432/postgres?sslmode=require`. La contraseña va en `POSTGRES_PASSWORD`,
   no dentro de la URL, así que no hace falta codificar sus símbolos.
3. No crear tablas a mano: las crea Flyway en el primer arranque de la API.

### 2. Cloudflare R2

1. En [dash.cloudflare.com](https://dash.cloudflare.com), con la cuenta del equipo: **R2 Object Storage**. Activar
   R2 pide un método de pago aunque se use solo el plan gratuito.
2. **Create bucket:** `orquidea-staging` (producción: `orquidea`), ubicación automática, clase Standard.
3. **Manage API tokens → Create API token:**
   - Nombre: `orquidea-staging-api` (producción: `orquidea-produccion-api`).
   - Permisos: **Object Read & Write**.
   - Alcance: **Apply to specific buckets only**, solo el bucket de ese entorno.
   - TTL: **Forever**. Si vence, la API deja de poder subir fotos.
   - Guardar el **Access Key ID**, el **Secret Access Key** y el **endpoint**: el secret se muestra una sola vez.
     El *Token value* (`cfat_...`) no lo usa la API.
4. Acceso público, en el bucket, **Settings**:
   - **Custom Domains → Connect Domain:** `fotos-staging.<dominio>` (producción: `fotos.<dominio>`). El dominio debe
     estar en la misma cuenta de Cloudflare.
   - Mientras no haya dominio: **Public Development URL (r2.dev) → Enable**. Tiene límite de peticiones y no se debe
     usar en producción.
5. CORS: solo si un frontend **web** lee las fotos desde JavaScript (`fetch`, canvas, service worker). La app móvil y
   las etiquetas `<img>` no lo necesitan. En **Settings → CORS Policy**:

   ```json
   [
     {
       "AllowedOrigins": ["https://<frontend-web>"],
       "AllowedMethods": ["GET", "HEAD"],
       "AllowedHeaders": ["*"],
       "MaxAgeSeconds": 3600
     }
   ]
   ```

### 3. Resend

Staging reutiliza la API key de producción: solo se configuran `RESEND_API_KEY` y `MAIL_REMITENTE`. Ver
[Resend compartido](#resend-compartido-entre-entornos).

### 4. Render

**[Pendiente A2]**: revisar estos pasos con lo que se hizo realmente en staging.

1. En [render.com](https://render.com): **New → Web Service** y conectar el repositorio de GitHub.
2. **Branch:** `dev` para staging (producción: `main`, o la rama que se defina).
3. **Language / Runtime:** Docker. Render usa el `Dockerfile` del repositorio; no hay comando de build ni de inicio.
4. **Region:** **Virginia (US East)**, la misma de Supabase. Render ofrece Oregon por defecto.
5. **Instance type:** **[Pendiente A2]** (Free en staging).
6. **Environment:** las variables de la [tabla](#variables-de-entorno). `PORT` no se configura: lo pone Render.
7. **Advanced → Health Check Path:** `/actuator/health`.
8. **Auto-Deploy:** activado, para desplegar con cada merge a la rama.
9. Primer despliegue: en el log deben aparecer `Successfully applied 19 migrations` y
   `Superadministrador inicial creado: <correo>`. El primer arranque tarda cerca de un minuto.

### 5. cron-job.org (solo con el plan gratuito de Render)

**[Pendiente A2]**: confirmar la configuración usada.

1. Crear una cuenta en [cron-job.org](https://cron-job.org) y un **cronjob** nuevo.
2. **URL:** `https://<servicio>.onrender.com/actuator/health`. Debe responder `{"status":"UP"}`.
3. **Frecuencia:** cada 10 minutos. Render apaga la instancia tras 15 minutos sin tráfico.
4. Activar las notificaciones de fallo: si el ping falla varias veces seguidas, la API está caída.

## Seguridad de la base de datos

Flyway crea las tablas en el esquema `public`, y Supabase expone ese esquema por su API REST (la *Data API*) a
cualquiera que tenga la **anon key**. Esa clave no es secreta: está pensada para ir dentro de las apps. Sin
protección, la tabla `usuarios`, con los hashes de las contraseñas, quedaría legible desde internet. Hay dos defensas,
y se usan las dos:

1. **Data API desactivada.** Al crear el proyecto (casilla *Enable Data API*) o después en
   **Project Settings → Data API**. La API del proyecto no la usa: se conecta por JDBC.
2. **RLS en todas las tablas** (migración `V19__habilitar_rls.sql`; para `flyway_schema_history`, el callback
   `afterMigrate.sql`, porque Flyway tiene esa tabla bloqueada mientras migra). Row Level Security activo y sin políticas: los
   roles `anon` y `authenticated` no ven ni modifican ninguna fila, aunque alguien vuelva a activar la Data API. La API
   no se ve afectada: se conecta como `postgres`, que es el dueño de las tablas (RLS no se aplica al dueño) y en
   Supabase además tiene el atributo `BYPASSRLS`.

Reglas para el código:

- **Cada tabla nueva activa RLS en su propia migración:** `ALTER TABLE <tabla> ENABLE ROW LEVEL SECURITY;`.
  `DatabaseSecurityTest` falla si alguna tabla queda sin RLS.
- No usar `FORCE ROW LEVEL SECURITY`: dejaría a la propia API sin acceso a sus datos.
- No alterar `flyway_schema_history` desde una migración: Flyway la tiene abierta en otra conexión mientras migra, y
  el arranque se queda colgado esperando el bloqueo. Lo que haya que hacerle va en `afterMigrate.sql`.
- Si algún día la API se conectara con un usuario que no sea el dueño de las tablas, ese usuario necesitaría políticas
  o el atributo `BYPASSRLS`.

Comprobación, con la anon key del proyecto (**Project Settings → API Keys**):

```bash
curl -s "https://<project-ref>.supabase.co/rest/v1/usuarios?select=*" \
  -H "apikey: <anon-key>" -H "Authorization: Bearer <anon-key>"
```

- Con la Data API desactivada, responde un error y ningún dato.
- Con la Data API activa, responde `[]`: RLS no deja ver ninguna fila.
- Si responde filas, falta RLS en esa tabla.

## Problemas conocidos

### La conexión directa de Supabase es solo IPv6

`db.<project-ref>.supabase.co` solo tiene IPv6, y Render no tiene salida IPv6: la conexión falla con
`UnknownHostException` o un timeout. Usar el **session pooler** (`aws-*-<region>.pooler.supabase.com`, puerto
`5432`), que es IPv4 y gratuito.

No usar el **transaction pooler** (puerto `6543`): no mantiene la sesión entre sentencias, lo que rompe las sentencias
preparadas del driver JDBC y los bloqueos que Flyway usa al migrar.

El pooler del plan Free admite pocas conexiones en total. Cada instancia de la API abre hasta `POSTGRES_POOL_MAXIMO`,
así que con `5` caben la API desplegada y alguien conectado desde local. Si aparece `max clients reached`, bajar ese
valor o revisar cuántas instancias están conectadas.

### `SSL error: Remote host terminated the handshake` al arrancar

Con muy poca CPU (0,1 en el plan gratuito de Render), el primer saludo SSL de la JVM tarda más de lo que espera el
pooler de Supabase (unos 6 s), y el pooler corta la conexión. El segundo intento entra, porque el código de cifrado ya
quedó cargado. Por eso Flyway reintenta la primera conexión hasta 5 veces (`spring.flyway.connect-retries` en
`application.yaml`, PR #26). En el log se ve `Retrying in 1 sec...` y después el arranque sigue normal.

Si una versión anterior al PR #26 falla así, agregar la variable `SPRING_FLYWAY_CONNECTRETRIES=10` y volver a
desplegar. Se escribe así, sin guion bajo entre `CONNECT` y `RETRIES`.

Si falla en todos los reintentos, no es esto: revisar `POSTGRES_URL`, sin saltos de línea ni espacios, y si la IP
quedó bloqueada en **Project Settings → Database → Network Bans**. Supabase bloquea las IPs con varios intentos fallidos
de contraseña.

### Memoria con fotos grandes en instancias de 512 MB

Decodificar una foto ocupa unos 4 bytes por píxel: unos 50 MB una de 12 MP y unos 200 MB una de 50 MP, más las
copias reducidas. El `Dockerfile` deja que la JVM use el 75 % de la memoria del contenedor, unos 384 MB de heap en una
instancia de 512 MB. Con dos fotos de 50 MP procesándose a la vez, la JVM se queda sin memoria (`OutOfMemoryError`), o
Render reinicia la instancia por exceder el límite.

En instancias de 512 MB (plan Free de Render): **[Pendiente A2]** confirmar los valores definitivos. Se recomiendan:

- `STORAGE_IMAGEN_PROCESAMIENTOS_SIMULTANEOS=1`: las fotos esperan su turno en vez de procesarse en paralelo.
- `STORAGE_IMAGEN_MEGAPIXELES_MAXIMOS=24`: cubre las fotos de casi todos los celulares. Las que pasan de ese límite
  se rechazan con 413 y un mensaje claro, en vez de tumbar la instancia.

Con 1 GB o más se pueden dejar los valores por defecto (`2` y `50`).

### Límite de ~100 MB por petición en el proxy

El proxy de la plataforma corta las peticiones de unos 100 MB. Crear una ficha con 10 fotos de 10 MB se acerca a ese
límite (la API acepta hasta 102 MB por petición). Si el proxy la corta, la app recibe un error de conexión o un 413 del
proxy, sin el mensaje de la API. Para evitarlo:

- La app debe reducir las fotos antes de subirlas. La API las deja en 1600 px de todos modos, así que no se pierde
  calidad.
- O crear la ficha con pocas fotos y agregar el resto con `POST /api/fichas-taxonomicas/{id}/fotos`, una por
  petición.

### `STORAGE_REPROCESAR_FOTOS` debe volver a `no`

`simular` y `aplicar` se usan una sola vez por entorno (ver
[procesamiento de fotos](api/procesamiento-de-fotos.md#reprocesar-las-fotos-existentes)). Con `aplicar` puesto, cada
reinicio vuelve a recorrer las fotos pendientes, y Render y Fly.io reinician la instancia en cada despliegue y cada
vez que se apaga por inactividad. Antes de `aplicar`, respaldar el bucket: R2 no guarda versiones anteriores.
Después, volver a `no`.

### Resend compartido entre entornos

Staging usa la misma API key y el mismo dominio de producción, así que:

- Los correos de staging son reales: llegan a la dirección que se escriba. Probar solo con correos del equipo.
- La cuota es una sola para los dos entornos (el plan gratuito de Resend permite unos 100 correos al día). Si staging
  la agota, producción deja de enviar los códigos de recuperación de contraseña.
- Poner "(staging)" en el nombre de `MAIL_REMITENTE` para distinguir los correos de prueba.
- Si se revoca o se rota la clave, hay que actualizarla en los dos entornos. Resend permite crear una clave por
  entorno con permiso de solo envío; es la opción más segura si el equipo la quiere.

### Swagger desactivado en producción

Con `SWAGGER_HABILITADO=false`, `/swagger-ui.html` y `/v3/api-docs` responden 404. Así no se publica el mapa completo
de la API. En staging queda en `true` para probar. La especificación sigue en `docs/api/openapi.json`.

### Plan gratuito de Render y el ping de cron-job.org

- La instancia se apaga tras **15 minutos sin tráfico**. La siguiente petición la arranca, pero tarda cerca de un
  minuto, y la app puede dar timeout. El ping de cron-job.org cada 10 minutos lo evita. Si el ping deja de
  funcionar, la API sigue disponible, solo que lenta en la primera petición tras cada pausa.
- El plan gratuito da unas **750 horas de instancia al mes por workspace**. Una instancia encendida todo el mes usa
  ~744. Dos servicios gratuitos con ping en el mismo workspace (por ejemplo, staging y producción) agotan las horas a
  mitad de mes, y Render los suspende hasta el mes siguiente.
- 512 MB de memoria y CPU compartida: ver [memoria](#memoria-con-fotos-grandes-en-instancias-de-512-mb).
- Supabase Free pausa el proyecto tras una semana sin actividad. El ping lo evita, porque `/actuator/health` consulta la
  base de datos. Un proyecto pausado se reactiva desde el panel.

### Si producción no usa el plan gratuito

- Ya no hace falta el ping de cron-job.org: la instancia no se apaga. Se puede mantener como monitor de
  disponibilidad.
- Con 1 GB de memoria o más se pueden subir los límites de fotos: `STORAGE_IMAGEN_MEGAPIXELES_MAXIMOS=50` y
  `STORAGE_IMAGEN_PROCESAMIENTOS_SIMULTANEOS=2`, o más con más memoria.
- Si Supabase pasa a un plan de pago, el pooler admite más conexiones y se puede subir `POSTGRES_POOL_MAXIMO`.

## Producción

Producción repite los pasos de staging con **recursos propios**: proyecto de Supabase, bucket y token de R2, y
secretos nuevos. Nada se comparte con staging, salvo la API key de Resend y, si se quiere, la cuenta de Cloudflare.

### Diferencias si se usa Fly.io

- **Base de datos.** Fly.io tiene salida IPv6, así que puede usar la conexión directa de Supabase:
  `POSTGRES_URL=jdbc:postgresql://db.<project-ref>.supabase.co:5432/postgres?sslmode=require` con usuario
  `postgres`, sin el sufijo `.<project-ref>`. El session pooler también sirve. Otra opción es la base de datos
  gestionada de Fly.io (Fly Postgres) en la misma región: en ese caso `POSTGRES_URL` apunta a su host interno, y
  V19 no estorba aunque ahí no haya Data API.
- **Región.** `iad` (Ashburn, Virginia), cerca de Supabase `us-east-1`.
- **Secretos.** Con `fly secrets set NOMBRE=valor ...`, no en `fly.toml`, que se sube al repositorio.
- **`fly.toml`.** Ejemplo, en la raíz del repositorio:

  ```toml
  app = "orquidea-api"
  primary_region = "iad"

  [build]
    dockerfile = "Dockerfile"

  [env]
    PORT = "8080"
    SWAGGER_HABILITADO = "false"

  [http_service]
    internal_port = 8080          # debe coincidir con PORT
    force_https = true
    auto_stop_machines = "off"    # o "stop" para ahorrar, con arranques lentos como en Render
    auto_start_machines = true
    min_machines_running = 1

    [[http_service.checks]]
      method = "GET"
      path = "/actuator/health"
      interval = "30s"
      timeout = "5s"
      grace_period = "90s"        # el arranque, con las migraciones, tarda cerca de un minuto

  [[vm]]
    memory = "1gb"                # con 512 MB aplican los límites de fotos de la sección de memoria
    cpu_kind = "shared"
    cpus = 1
  ```

- **Despliegue.** `fly launch --no-deploy` (usar el `fly.toml` anterior), `fly secrets set ...` y `fly deploy`.
- **Ping.** Con `auto_stop_machines = "off"` no hace falta cron-job.org.

### Migrar datos de staging a producción (si hiciera falta)

Lo recomendable es que producción arranque vacía y que el comité cargue el contenido real. Si hay que llevar datos de
staging:

1. No arrancar la API de producción antes: la base de datos debe estar vacía.
2. Copiar la base de datos con `pg_dump` y `pg_restore`, en versión 17 o mayor (la de Supabase):

   ```bash
   pg_dump "postgresql://postgres.<ref-staging>:<contraseña>@<host-pooler>:5432/postgres" \
     --schema=public --no-owner --no-privileges --format=custom --file=staging.dump

   pg_restore --no-owner --no-privileges \
     --dbname="postgresql://postgres.<ref-produccion>:<contraseña>@<host-pooler>:5432/postgres" staging.dump
   ```

   El volcado incluye `flyway_schema_history` y el estado de RLS, así que Flyway no repite migraciones.
3. Copiar las fotos de bucket a bucket, por ejemplo con [rclone](https://rclone.org/s3/#cloudflare-r2), configurando
   un remoto por bucket con su token: `rclone copy r2-staging:orquidea-staging r2-produccion:orquidea`. Las claves no
   cambian, así que las fotos quedan enlazadas sin tocar la base de datos.
4. Revisar los usuarios copiados: borrar los de prueba y cambiar las contraseñas. El superadministrador de staging
   pasa a producción, y como ya existe uno, `SUPERADMIN_*` no crea otro.
5. Arrancar la API de producción.

### Checklist de puesta en producción

- [ ] **Secretos nuevos**, distintos a los de staging: `JWT_SECRETO`, `POSTGRES_PASSWORD`,
      `SUPERADMIN_CONTRASENA` y el token de R2.
- [ ] **Supabase:** proyecto propio en `us-east-1`, Data API desactivada y session pooler (o conexión directa en Fly.io).
- [ ] **RLS:** tras el primer arranque, `select relname from pg_class where relnamespace = 'public'::regnamespace and relkind = 'r' and not relrowsecurity;`
      en el SQL Editor no devuelve filas, y la [comprobación con la anon key](#seguridad-de-la-base-de-datos) no
      devuelve datos.
- [ ] **R2:** bucket propio (`orquidea`) y token limitado a ese bucket.
- [ ] **Dominio:** subdominio propio conectado al bucket (`fotos.<dominio>`) y en `STORAGE_URL_PUBLICA`. Nada de r2.dev.
- [ ] **CORS:** en el bucket, solo si hay frontend web que lea fotos desde JavaScript; `CORS_ORIGENES_PERMITIDOS` en la
      API, solo si hay frontend web.
- [ ] **Swagger:** `SWAGGER_HABILITADO=false`.
- [ ] **Fotos:** límites de memoria acordes al tamaño de la instancia y `STORAGE_REPROCESAR_FOTOS=no`.
- [ ] **Correo:** `MAIL_REMITENTE` de un dominio verificado en Resend, sin "(staging)".
- [ ] **Superadministrador:** `SUPERADMIN_*` con los datos reales del comité. Comprobar en el log que se creó, ingresar
      y cambiar la contraseña.
- [ ] **Región:** API y base de datos en la misma región.
- [ ] **Health check:** `/actuator/health` responde `{"status":"UP"}`; ping o monitor configurado.
- [ ] **App móvil:** apunta a la URL de producción de la API.
