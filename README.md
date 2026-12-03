# CloroCheck — aplicación Android

Aplicación Kotlin + Jetpack Compose para gestionar mediciones de cloro y alertas mediante una API REST.

## Estado de implementación

- Interfaz de registro, historial, filtros, detalle, acciones correctivas y alertas.
- Arquitectura MVVM, Repository, StateFlow y Retrofit + Gson.
- **Room fue retirado:** no hay persistencia local. Las mediciones y alertas se consultan al backend.
- Los contratos Retrofit están definidos, pero el backend Spring Boot y la API externa **todavía están pendientes**.
- Sin backend ejecutándose se mostrará un aviso de conexión y no se podrán registrar ni consultar datos.

## Contrato API esperado

Base URL de desarrollo (emulador Android): `http://10.0.2.2:8080/` (archivo `data/remote/RetroFitInstance.kt`).

**Mediciones:** `GET /api/v1/mediciones`, `GET /api/v1/mediciones/{id}`, `POST /api/v1/mediciones`, `PUT /api/v1/mediciones/{id}`, `PATCH /api/v1/mediciones/{id}/accion`, `DELETE /api/v1/mediciones/{id}`.

**Alertas:** `GET /api/v1/alertas`, `GET /api/v1/alertas/abiertas`, `GET /api/v1/alertas/{id}`, `POST /api/v1/alertas`, `PATCH /api/v1/alertas/{id}/accion`, `PATCH /api/v1/alertas/{id}/cerrar`, `DELETE /api/v1/alertas/{id}`, `DELETE /api/v1/alertas/medicion/{medicionId}`.

Se espera que el servidor devuelva fechas como `Long` en **milisegundos**, estados de medición como `NORMAL`, `ADVERTENCIA` o `CRITICO`, y use `204 No Content` para operaciones DELETE.

**Importante:** el backend debe clasificar las mediciones y coordinar creación/eliminación de alertas. El móvil no crea alertas simultáneamente después de registrar una medición, para evitar duplicados.

## Ejecución

1. Abrir este proyecto con Android Studio, SDK 37 y JDK compatibles con el Gradle Wrapper.
2. Sincronizar Gradle; ejecutar `gradlew.bat :app:assembleDebug` desde Windows para comprobar compilación.
3. Levantar el backend local en el puerto 8080 con los contratos anteriores.
4. Usar un emulador Android: `10.0.2.2` apunta al PC anfitrión. Para teléfono físico cambiar la URL a una dirección accesible por el teléfono.
5. Android 17 (API 37): conceder el permiso de red local cuando se solicite. El tráfico HTTP sin cifrar se permite solo en **debug** para conectar con el backend local. Para producción utilizar HTTPS.

## Pendiente para evaluación

- Microservicios y base de datos operativos, integración HTTP verificada y API externa visible.
- Se incluye una prueba unitaria inicial de límites de `EstadoCloro`; sigue pendiente alcanzar y demostrar el 80% de cobertura exigido.
- APK firmado y entrega segura de llave `.jks`.
- Evidencias de GitHub/Trello e información de integrantes (completar para la entrega final).

> Los rangos de cloro utilizados en el proyecto deben validarse contra requisitos aplicables antes de uso real.
