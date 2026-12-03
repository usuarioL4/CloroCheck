# CloroCheck

App Android (Kotlin + Jetpack Compose) para registrar mediciones de cloro y gestionar alertas, con un backend de microservicios Spring Boot (Java 21, Maven, JWT, Swagger, H2) que se levanta con Docker Compose.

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

**auth-service** (públicos salvo `/me`): `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `GET /api/v1/auth/me`.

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

### Pruebas

```bash
./gradlew :app:testDebugUnitTest            # EstadoCloroTest, ValidadoresTest
cd backend/medicion-service && mvn test      # clasificación de estado
```

## Cambios adicionales (corrección de retroalimentación)

- Cámara en detalle de medición: permite tomar una fotografía de la acción y subirla por Retrofit al backend; la respuesta confirma `fotoDisponible`. Máximo 5 MB. Se conserva en el volumen persistente del servicio.
- Consultas filtradas por `uid` del JWT; no se puede acceder a registros de otro usuario por ID.
- Se añadieron pruebas unitarias de autorización por usuario y sincronización de alertas a ambos microservicios.
- La consola H2 se deshabilitó por defecto, se eliminó la configuración local del SDK y la restricción del JDK 25; Android Studio usará su JDK configurado.
- Ver detalles y advertencias de migración en `backend/README_CORRECCIONES.md`.

## Pendiente

- La pauta final también solicita una API externa distinta de los microservicios propios.
- Cobertura verificada del 80 %, APK firmado y evidencias de GitHub/Trello.
- Para producción: HTTPS y un `JWT_SECRET` propio.

> Los rangos de cloro deben validarse contra los requisitos aplicables antes de uso real.
