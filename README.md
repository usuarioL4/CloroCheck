# CloroCheck

**Nombre de la app:** CloroCheck — Medición de cloro en línea
**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles · Evaluación Final Transversal · Duoc UC

## Integrantes

| Nombre completo | Rol / aportes |
|---|---|
| **[COMPLETAR: nombre y apellidos]** | Único integrante: app Android, microservicios, pruebas, firma del APK y documentación |

- Repositorio GitHub: **[COMPLETAR: URL del repositorio público]**
- Tablero Trello: **[COMPLETAR: URL del tablero]**

App Android (Kotlin + Jetpack Compose) para registrar mediciones de cloro y gestionar alertas, con un backend de microservicios Spring Boot (Java 21, Maven, JWT, Swagger, H2) que se levanta con Docker Compose.

## Funcionalidades

- Registro de usuarios, inicio de sesión (JWT), recuperación de contraseña con código temporal y edición de perfil.
- **4 roles** con privilegios distintos: ADMINISTRADOR, SUPERVISOR, OPERADOR y CONSULTOR (verificados en el backend con Spring Security y reflejados en la interfaz).
- CRUD de mediciones de cloro contra los microservicios; el backend clasifica el estado (NORMAL / ADVERTENCIA / CRITICO) y genera alertas.
- Alertas con acción correctiva, cierre manual (SUPERVISOR/ADMINISTRADOR) y cierre automático al normalizarse el nivel.
- **Borradores locales (SQLite)**: CRUD sin conexión por usuario y envío posterior al servidor.
- **Recursos nativos (2):** cámara (foto de la acción correctiva, vía `FileProvider`) y notificaciones locales de alerta; el JWT se guarda cifrado con Android Keystore.
- **API externa (Open-Meteo):** tarjeta de clima en el panel de inicio con una recomendación de medición según la temperatura.
- Formularios con validación por campo (borde, texto de apoyo e ícono), animaciones de navegación y de componentes.
- Arquitectura MVVM, estado desacoplado con `StateFlow`, repositorios con interfaces (`FuenteMediciones`, `FuenteBorradores`, `FuenteClima`).

## Endpoints usados

### Propios (microservicios Spring Boot, ver detalle más abajo)

| Servicio | Puerto | Endpoints principales |
|---|---|---|
| auth-service | 8081 | `POST /api/v1/auth/register`, `POST /login`, `GET /me`, `PUT /perfil`, `POST /reset-password`, `GET /usuarios`, `PATCH /usuarios/{id}/rol`, `POST /usuarios/{id}/codigo` |
| medicion-service | 8082 | `GET/POST /api/v1/mediciones`, `GET/PUT/DELETE /{id}`, `PATCH /{id}/accion`, `POST/GET /{id}/foto` |
| alerta-service | 8083 | `GET /api/v1/alertas`, `GET /abiertas`, `GET /{id}`, `PATCH /{id}/accion`, `PATCH /{id}/cerrar`, `DELETE /{id}` |

### Externo (consumido con Retrofit)

| API | Endpoint | Uso |
|---|---|---|
| [Open-Meteo](https://open-meteo.com/en/docs) (pública, sin API key) | `GET https://api.open-meteo.com/v1/forecast?latitude=..&longitude=..&current=temperature_2m,relative_humidity_2m,wind_speed_10m` | Temperatura, humedad y viento en el panel de inicio. Usa un cliente OkHttp **separado**: el JWT propio nunca se envía a terceros. |

Código: `data/remote/ClimaApiService.kt`, `ClimaRepository.kt`, `ClimaViewModel.kt`. La ubicación de referencia está en `ClimaViewModel` (`LATITUD_PREDETERMINADA` / `LONGITUD_PREDETERMINADA`).

## APK firmado y keystore

| Elemento | Ubicación |
|---|---|
| APK firmado (release) | `apk/clorocheck-release.apk` |
| Keystore `.jks` | `keystore/clorocheck-release.jks` (alias `clorocheck`) |
| Credenciales de firma | `keystore.properties` (raíz) — se versiona a propósito porque lo exige la pauta; clave solo para este proyecto académico |
| Configuración de firma | `app/build.gradle.kts` → `signingConfigs { release }` |

Generar el APK:

```bash
./gradlew :app:assembleRelease
# salida: app/build/outputs/apk/release/app-release.apk
copy app\build\outputs\apk\release\app-release.apk apk\clorocheck-release.apk    # Windows
```

Verificar la firma: `apksigner verify --print-certs apk/clorocheck-release.apk` (herramienta de Android SDK build-tools).
En el release el tráfico HTTP en claro solo se permite hacia `10.0.2.2`, `localhost` y `127.0.0.1` (`res/xml/network_security_config.xml`); la API externa usa HTTPS.

## Código fuente

- App móvil: carpeta `app/`
- Microservicios: carpeta `backend/` (`auth-service`, `medicion-service`, `alerta-service`)

## Estructura

```
CloroCheck/
├── app/       → app Android (MVVM: model, data/remote, data/local, data/repository, validation, ui, util)
└── backend/   → microservicios + docker-compose.yml
    ├── auth-service      (8081) registro, login y emisión del JWT
    ├── medicion-service  (8082) mediciones; valida, clasifica el estado y pide la alerta
    └── alerta-service    (8083) alertas y acciones correctivas
```

## Backend

Cada servicio es un proyecto Spring Boot independiente con su propia base H2 (archivo en `./data`, persiste al reiniciar), JWT (Spring Security + jjwt) y Swagger (springdoc).

### Con Docker (recomendado)

Requiere Docker Desktop. No hace falta tener Java ni Maven instalados.

```bash
cd backend
docker compose build
docker compose up          # o: docker compose up --build
```

Antes de levantar los servicios, copia `backend/.env.example` como `backend/.env` y configura `JWT_SECRET` (compartido entre servicios) e `INTERNAL_SERVICE_KEY` (comunicación privada de mediciones a alertas). Usa valores largos, aleatorios, no los subas a GitHub.

| Servicio | Swagger UI |
|---|---|
| auth-service | http://localhost:8081/swagger-ui.html |
| medicion-service | http://localhost:8082/swagger-ui.html |
| alerta-service | http://localhost:8083/swagger-ui.html |

La consola H2 está **desactivada por defecto**. JDBC URL dentro del contenedor: `jdbc:h2:file:./data/<auth|medicion|alerta>-db`, usuario `sa`, sin clave. Para proteger el entorno de desarrollo, los puertos Docker se publican solamente en la interfaz local.
Los datos quedan en volúmenes Docker (`docker compose down` los conserva; `docker compose down -v` los borra).

### Sin Docker

Requiere JDK 21 y Maven. En tres terminales:

```bash
cd backend/auth-service     && mvn spring-boot:run
cd backend/alerta-service   && mvn spring-boot:run
cd backend/medicion-service && mvn spring-boot:run
```

### Probar con Swagger

1. En auth-service: `POST /api/v1/auth/register` (o `/login`) y copia el `token` de la respuesta.
2. En cualquier Swagger, botón **Authorize** → pega el token (sin escribir "Bearer").
3. En medicion-service: `POST /api/v1/mediciones` con `nivel` fuera de 3.0–5.0 → el estado se calcula en el servidor y se crea una alerta en alerta-service (se ve en `GET /api/v1/alertas/abiertas`).

### Endpoints

**auth-service**: registro y login públicos, `GET /api/v1/auth/me`, `PUT /api/v1/auth/perfil`, `POST /api/v1/auth/reset-password` (público con código temporal), `GET /api/v1/auth/usuarios`, `PATCH /api/v1/auth/usuarios/{id}/rol`, `POST /api/v1/auth/usuarios/{id}/codigo` (administrador).

**medicion-service** (JWT): `GET /api/v1/mediciones`, `GET /{id}`, `POST`, `PUT /{id}`, `PATCH /{id}/accion`, `DELETE /{id}`, `POST /{id}/foto` (multipart), `GET /{id}/foto`. Todos los registros pertenecen al usuario autenticado.

**alerta-service** (JWT): `GET /api/v1/alertas`, `GET /abiertas`, `GET /{id}`, `PATCH /{id}/accion`, `PATCH /{id}/cerrar`, `DELETE /{id}`. Los endpoints internos `POST`, `PUT /medicion/{id}/sincronizar` y `DELETE /medicion/{id}` requieren además la llave de comunicación interna.

Errores con formato único `{ status, mensaje, detalles }`; en un 400 de validación `detalles` trae un mensaje por campo. Sin token válido: 401.

### Reglas que aplica el servidor

- Estado de la medición: `CRITICO` < 2.0 o > 6.0 · `ADVERTENCIA` 2.0–2.99 y 5.01–6.0 · `NORMAL` 3.0–5.0.
- Si el estado es anormal, medicion-service crea o actualiza una alerta abierta mediante alerta-service (reenvía el JWT y la llave interna). Al pasar a `NORMAL` se cierra la alerta abierta; al borrar una medición se borran sus alertas. Si la sincronización falla, responde 503; **esto no es una transacción distribuida**.
- Validación (Bean Validation): granja y punto obligatorios (máx. 80), nivel entre 0 y 100, acción correctiva de 5 a 255 caracteres, correo válido, contraseña de 8+ caracteres con letras y números.

## App Android

Abrir con Android Studio y ejecutar en un emulador (`10.0.2.2` apunta al PC; para un teléfono físico cambia `HOST` en `data/remote/RetroFitInstance.kt` por la IP del PC). Levantar antes el backend.

- **Login y registro** (`LoginScreen`, `CrearCuentaScreen`) con Retrofit contra auth-service. El JWT se guarda cifrado con Android Keystore en el dispositivo y un interceptor OkHttp lo envía en cada petición; si el servidor responde 401 se cierra la sesión.
- **Formularios**: cada campo marca su propio error (`isError`, texto de apoyo animado e ícono) con `CampoFormulario`. Las reglas están en `validation/Validadores.kt` (sin dependencias de Android) y los ViewModels publican los errores por campo. Si el servidor rechaza un dato (400), su mensaje se muestra en el campo correspondiente.
- **Estado de la medición**: lo calcula el backend; la app solo lo muestra.
- **Animaciones**: transiciones entre pantallas, entrada de login/registro, aparición del mensaje de error, contadores del panel, cambio de color del estado, movimiento de listas y tarjetas.
- **Notificación**: al registrar una medición que genere una alerta nueva se muestra una notificación local.

### Pruebas y cobertura

```bash
./gradlew :app:testDebugUnitTest         # JUnit + MockK + coroutines-test
./gradlew :app:jacocoLogicaReport        # reporte HTML: app/build/reports/jacoco/jacocoLogicaReport/html/index.html
./gradlew :app:jacocoLogicaVerificar     # falla si la cobertura de líneas de la lógica es menor a 80 %
cd backend/medicion-service && mvn test  # idem en alerta-service y auth-service
```

La cobertura se mide sobre la **lógica** (ViewModels, repositorios, validaciones y modelo), que es donde la pauta pide las pruebas. Quedan fuera la UI Compose, el tema, la navegación y las clases que dependen del framework Android (`SesionStore`, `BorradorDb`, notificaciones).
**Cobertura medida: [COMPLETAR con el % del reporte JaCoCo]**

## Cambios adicionales (corrección de retroalimentación)

- Cámara en detalle de medición: permite tomar una fotografía de la acción y subirla por Retrofit al backend; la respuesta confirma `fotoDisponible`. Máximo 5 MB. Se conserva en el volumen persistente del servicio.
- Consultas filtradas por `uid` del JWT; no se puede acceder a registros de otro usuario por ID.
- Se añadieron pruebas unitarias de autorización por usuario y sincronización de alertas a ambos microservicios.
- La consola H2 se deshabilitó por defecto, se eliminó la configuración local del SDK y la restricción del JDK 25; Android Studio usará su JDK configurado.
- Ver detalles y advertencias de migración en `backend/README_CORRECCIONES.md`.

## Avance EFT

Consulta [GUIA_EFT.md](GUIA_EFT.md) para la configuración de administrador, la explicación de MVVM, persistencia, roles, recuperación, pruebas y pasos de demostración. El registro público crea OPERADOR. La base local SQLite guarda borradores por usuario.

## Evidencia de trabajo colaborativo

- Historial de commits: **[COMPLETAR: URL de /commits]** (commits por persona).
- Planificación en Trello: **[COMPLETAR: URL]** (tarjetas por funcionalidad).

> Los rangos de cloro deben validarse contra los requisitos aplicables antes de uso real. Para producción: HTTPS y un `JWT_SECRET` propio.
