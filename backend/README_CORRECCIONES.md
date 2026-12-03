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

`docker compose exec medicion-service ...` no ejecuta Maven: la imagen final contiene JRE solamente. Para correr JUnit, usar Maven en `backend/medicion-service` y `backend/alerta-service`: `mvn test` (JDK 21).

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
