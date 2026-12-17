# CloroCheck — Backend corregido (Docker, JWT y H2)

## Ejecución

1. Copia `.env.example` como `.env` en la carpeta `backend`.
2. Define **JWT_SECRET** e **INTERNAL_SERVICE_KEY** como valores largos y aleatorios, iguales en los servicios.
3. Ejecuta `docker compose up --build -d` desde `backend/`.
4. Consulta los logs: `docker compose logs -f` y el estado: `docker compose ps`.

Swagger (en el computador anfitrión):
- Auth: `http://localhost:8081/swagger-ui.html`
- Mediciones: `http://localhost:8082/swagger-ui.html`
- Alertas: `http://localhost:8083/swagger-ui.html`

Android en el emulador usa `10.0.2.2` y los mismos tres puertos. Las conexiones HTTP sin TLS están habilitadas **solo para builds debug**; no desplegar en Internet así.

## Cambios de seguridad

Las consultas de mediciones/alertas filtran usando `uid` validado del JWT. Las rutas de un recurso ajeno devuelven 404. Las alertas automáticas se sincronizan exclusivamente a través de peticiones autenticadas que incluyen `X-Internal-Service-Key`.

Los datos de H2 anteriores a este cambio no tienen `usuario_id`: seguirán físicamente en las bases, pero **no serán visibles ni manipulables** desde las consultas por usuario. Para comenzar una demo limpia, respaldar primero si interesa conservar los datos, luego detener contenedores y usar `docker compose down -v` (¡elimina H2 y fotografías del backend!). Volver a arrancar y crear usuarios nuevos. En la migración se deja `usuario_id` nullable para evitar que `ddl-auto=update` falle con bases antiguas; todo nuevo registro recibe dueño obligatoriamente mediante código.

## Sincronización entre mediciones y alertas

- Crear nivel anormal: alerta abierta.
- Editar nivel anormal: actualiza la alerta abierta si existe (idempotente).
- Volver a NORMAL: cierra la alerta abierta.
- Eliminar medición: borra alertas asociadas antes de confirmar el borrado.
- Si alerta-service no responde: medicion-service devuelve **503**, en vez de reportar éxito parcial.

**Limitación importante:** H2 distintas + HTTP no forman una transacción distribuida. Puede haber inconsistencias si el backend falla *después* de sincronizar con el otro servicio y *antes* de confirmar la transacción local. Para una solución de producción haría falta un outbox/saga con reconciliación; esta versión es académica y agrega operación idempotente y propagación de errores, no garantiza atomicidad global.

## Foto con cámara

`POST /api/v1/mediciones/{id}/foto` (multipart, parte `archivo`, JPG/PNG, máximo 5 MB) requiere JWT del propietario. `GET /api/v1/mediciones/{id}/foto` permite recuperarla. Se almacena dentro del volumen H2 del servicio de mediciones en `data/fotos/<usuarioId>/` y `MedicionResponse` expone `fotoDisponible`.

En Android, abrir el detalle de una medición, pulsar **Tomar fotografía de la acción**, capturar y volver a la app. `FileProvider` pasa el archivo a la app de cámara y el ViewModel sube la foto con Retrofit. El permiso de cámara no se requiere cuando una app externa hace la captura.

## Pruebas sugeridas / automatizadas

`docker compose exec medicion-service ...` no ejecuta Maven: las imágenes finales contienen JRE solamente. Para correr JUnit, usar Maven con JDK 21 desde cada carpeta: `backend/auth-service`, `backend/medicion-service` y `backend/alerta-service` (`mvn test`). En auth-service se añadieron pruebas para emisión, hash, expiración, consumo y rechazo de códigos inválidos.

Prueba manual mínima:

1. Registrar usuario A y B en auth-service.
2. Crear una medición con el token de A; consultar con B: no debe aparecer.
3. Consultar `/mediciones/{id}` con B: 404; con A: 200.
4. Crear una medición CRITICO con A y comprobar que aparece una alerta abierta.
5. Actualizarla a NORMAL y verificar que la alerta dejó de estar abierta.
6. Probar `PUT` otra vez con nivel anormal: una alerta nueva, sin duplicar en repeticiones.
7. Adjuntar una imagen al detalle y comprobar `fotoDisponible: true`.
8. Detener `alerta-service`, intentar registrar medición anormal y comprobar 503 sin crear una nueva medición.

## Pendientes fuera de esta corrección

- Prueba real en Android Studio y con Docker; no se ha podido compilar ni ejecutar aquí.
- La pauta también exige API externa independiente, cobertura del 80% de código lógico Android, APK firmado y evidencias Git/Trello.
- Seguridad de producción: TLS, validación fuerte del origen de la comunicación interna, secretos por entorno, rotación de claves y reconciliación asincrónica de eventos.

## Autenticación, roles y recuperación de contraseña

`auth-service` expone los endpoints que consume Android:

- `POST /api/v1/auth/register` y `POST /api/v1/auth/login`: nuevas cuentas reciben `OPERADOR`; el JWT lleva el claim firmado `rol`.
- `GET /api/v1/auth/me` y `PUT /api/v1/auth/perfil`: consulta y edición de perfil. La edición exige la contraseña actual y devuelve un JWT nuevo.
- `GET /api/v1/auth/usuarios` y `PATCH /api/v1/auth/usuarios/{id}/rol`: administración restringida al rol `ADMINISTRADOR`.
- `POST /api/v1/auth/usuarios/{id}/codigo`: un administrador emite un código de recuperación para una cuenta no administradora. Se generan 24 bytes aleatorios, se persiste solamente SHA-256, se devuelve el código una sola vez y vence a los 15 minutos.
- `POST /api/v1/auth/reset-password`: endpoint público que exige correo, código vigente y una contraseña válida. Compara el hash en tiempo constante, actualiza con BCrypt e invalida el código. Una respuesta exitosa es HTTP 204.

### Administrador fijo para pruebas académicas

El `auth-service` crea automáticamente esta cuenta al iniciar, sin configurar variables adicionales ni editar `.env`:

- **Correo:** `admin@clorocheck.cl`
- **Contraseña:** `CloroCheckAdmin2026!`

En cada inicio, el bootstrap garantiza que esa cuenta tenga el rol `ADMINISTRADOR` y restaura la contraseña fija si fue modificada. Esto es deliberado para facilitar las demostraciones y recuperar el acceso durante las pruebas. **Las credenciales son públicas y exclusivamente académicas: no desplegar este backend en Internet ni reutilizar esta contraseña en producción.**

El archivo `.env` solo contiene `JWT_SECRET` e `INTERNAL_SERVICE_KEY`; el administrador no depende de variables de entorno.

Ejemplo de arranque desde `backend/`:

```powershell
Copy-Item .env.example .env
notepad .env
# Cambia JWT_SECRET e INTERNAL_SERVICE_KEY para tu entorno local.
docker compose up -d --build
docker compose logs --tail=80 auth-service
```

Los tres servicios leen el claim `rol` del JWT. `CONSULTOR` no puede crear/editar mediciones; solo `ADMINISTRADOR` puede eliminar; `ADMINISTRADOR` y `SUPERVISOR` pueden cerrar alertas. Los cambios de rol aplican al volver a iniciar sesión, ya que los JWT existentes conservan el claim hasta que expiran.

Limitaciones deliberadas de esta versión académica: el código se entrega fuera de la app después de verificar identidad (no se envía correo/SMS), no hay rate limiting ni revocación inmediata de JWT después de cambiar contraseña; usa HTTPS y añade controles de abuso antes de un despliegue público.
