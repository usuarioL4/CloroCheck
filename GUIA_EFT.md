# CloroCheck — guía de estudio y ejecución del avance EFT

## 1. Qué cambió
- Cuatro roles con autorización real en los tres microservicios y controles visuales en Android.
- Perfil editable (nombre y correo, exige contraseña actual) y recuperación mediante código temporal emitido por administrador.
- Edición completa de mediciones con PUT, reutilizando el formulario de registro.
- CRUD de borradores en SQLite local, con envío manual al backend; no requiere Room ni KSP.
- Interfaces FuenteMediciones y FuenteBorradores para desacoplar ViewModels de implementaciones concretas.
- Cámara y notificaciones conservadas; se añadió aviso de nuevas alertas al enviar borradores.
- Pruebas nuevas para roles, edición, persistencia a través del repositorio de borradores y recuperación en el modelo de usuario. Se corrigió una expectativa de sesión y se eliminaron tests obsoletos del antiguo paquete com.example.myapplication (había una importación inexistente).
- Se agregaron la API externa (Open-Meteo, tarjeta de clima en Inicio), la firma del APK release y los reportes JaCoCo (ver README).

## 2. Cómo levantar el proyecto en Windows

1. Descomprime el ZIP. Abre PowerShell en la carpeta raíz. Conserva una copia de tus bases de datos antes de actualizar; no borres volúmenes.
2. Configura Docker Desktop:

```powershell
cd backend
Copy-Item .env.example .env
notepad .env
```

Si ya tienes un `.env`, NO lo sobrescribas: conserva sus secretos y agrega las nuevas variables. Configura `JWT_SECRET` e `INTERNAL_SERVICE_KEY` con valores largos y aleatorios. Usa un correo nuevo y una contraseña privada de al menos 12 caracteres para `ADMIN_EMAIL` y `ADMIN_PASSWORD`. No uses una cuenta previamente registrada: el inicializador no eleva cuentas existentes. No publiques `.env`. Después de inicializar correctamente el administrador, puedes quitar esas variables y recrear el contenedor.

```powershell
docker compose up -d --build
docker compose ps
docker compose logs --tail=80 auth-service medicion-service alerta-service
```

Swagger: http://localhost:8081/swagger-ui.html (auth), http://localhost:8082/swagger-ui.html (mediciones), http://localhost:8083/swagger-ui.html (alertas).

3. Abre la raíz del proyecto en Android Studio. Usa el Gradle wrapper y SDK 37 que ya declaraba el proyecto. No se cambiaron las versiones del catálogo. Sincroniza y ejecuta debug en un emulador: 10.0.2.2 representa el PC. Los servicios Docker escuchan en 127.0.0.1; un teléfono físico requiere una configuración LAN específica del host, firewall y URL, o HTTPS. No expongas el backend de desarrollo a Internet.
4. Vuelve a iniciar sesión si tenías una instalación anterior. Ahora el JWT exige un rol. La duración del token de auth es 15 minutos; al expirar, una solicitud autenticada obtiene 401 y la app vuelve al login. Los cambios de permisos se reflejan al reautenticar; los JWT emitidos antes de una modificación de rol o contraseña pueden seguir siendo válidos hasta su expiración. No se implementó revocación distribuida inmediata.

La base H2 usa ddl-auto=update; el campo rol nuevo tiene valor por defecto OPERADOR y version tiene default 0. La migración sobre datos existentes no fue ejecutada aquí; respaldar primero.

## 3. Arquitectura y flujo

```text
Jetpack Compose (Screen) -> ViewModel (StateFlow, validaciones)
                         -> Repository (abstracción / implementación)
                            |-> Retrofit + OkHttp -> REST -> Spring Boot -> H2
                            |-> SQLiteOpenHelper -> borradores.db
```

MainActivity crea repositorios y ViewModels e inyecta dependencias. AppNavigation conecta pantallas y callbacks. collectAsStateWithLifecycle transforma StateFlow en estado observable de Compose. Cuando cambia el valor, Compose recompone la parte necesaria. El componente visual no llama al DAO ni a Retrofit directamente. Validadores.kt concentra las reglas de campos. CampoFormulario representa errores con borde, texto e icono.

En backend: Controller recibe HTTP/JSON; DTO define el contrato; Service implementa reglas de negocio; Repository JPA persiste; Entity se mapea a una tabla. Spring Security valida token y permisos antes de llegar al controller. Cada servicio tiene su propia base H2 persistente y su puerto.

## 4. Roles y JWT

| Permiso (datos propios) | ADMINISTRADOR | SUPERVISOR | OPERADOR | CONSULTOR |
|---|---|---|---|---|
| Consultar | Sí | Sí | Sí | Sí |
| Registrar, editar, acción, foto | Sí | Sí | Sí | No |
| Cerrar alertas manualmente | Sí | Sí | No | No |
| Eliminar medición remota | Sí | No | No | No |
| Administrar cuentas y roles | Sí | No | No | No |

Todos los roles conservan el aislamiento por uid para las mediciones y alertas: no hay acceso global a datos de otras cuentas. El administrador administra usuarios, no sus mediciones. Esta fue una decisión para conservar el contrato original de propiedad y evitar inconsistencia al sincronizar alertas entre servicios. Las alertas también se cierran automáticamente cuando se normaliza el nivel; eso es una regla del negocio, no la acción manual de cierre.

`Usuario.java` contiene un `Rol` enum persistido como texto. `AuthService.registrar` crea un operador y nunca recibe un rol del formulario. `JwtService.generar` agrega el claim `rol` al JWT junto a uid y nombre. `JwtAuthFilter` verifica firma/expiración y convierte el rol en autoridad `ROLE_...`. `SecurityConfig` usa `hasRole`/`hasAnyRole` por ruta y método. `CurrentUser.id()` protege la propiedad en el servicio. 401 significa que falta autenticación válida; 403 significa que se conoce al usuario pero no tiene permiso.

En Kotlin, `Rol.kt` define permisos para UI; `AuthRepository` guarda id/rol/token en `SesionStore` (token cifrado con Keystore). OkHttp agrega `Authorization: Bearer ...`. Mostrar u ocultar botones mejora UX, pero NO protege por sí mismo: la protección real es Spring Security.

## 5. Perfil y recuperación

Perfil: Pantalla -> AuthViewModel -> AuthRepository -> AuthApiService -> PUT /api/v1/auth/perfil. El backend verifica la contraseña actual, evita correos duplicados, cambia nombre/correo y devuelve un nuevo JWT. El uid permanece igual.

Recuperación sin correo automatizado: el administrador verifica identidad fuera de la app (por ejemplo, presencialmente), abre Mi perfil > Administrar usuarios y emite un código para la cuenta. El servidor genera 24 bytes aleatorios, guarda únicamente SHA-256 del código y su expiración, y lo devuelve una vez. El usuario en Login > Olvidé mi contraseña introduce correo, código y nueva contraseña. El servidor comprueba código/expiración, guarda hash BCrypt de la nueva contraseña e invalida el código. `@Version` permite detectar cambios concurrentes. No compartir códigos por canales públicos. Este flujo no sustituye recuperación automatizada de producción ni incluye revocación inmediata o rate limiting de producción.

## 6. CRUD remoto y alertas

- GET lista/consulta, POST registra, PUT edita granja/punto/nivel, PATCH modifica acción, DELETE elimina.
- Editar: `DetalleScreen` llama a `prepararEdicion`, carga `RegistroFormState`, navega a `editar/{medicionId}` y ejecuta `guardarEdicion`. El ViewModel valida y llama al repositorio con PUT, conservando la acción anterior.
- El servidor decide NORMAL (3–5), ADVERTENCIA (2 a menos de 3 o más de 5 hasta 6), CRITICO (menos de 2 o más de 6); son reglas del caso simulado, no recomendaciones sanitarias universales.
- `MedicionService` persiste y llama a `AlertaClient` (RestClient) con JWT y llave interna. Alerta-service crea o sincroniza la alerta; al normalizar se cierra; al eliminar la medición se eliminan alertas asociadas. No es una transacción distribuida: existe riesgo de inconsistencias ante fallos entre servicios.

## 7. CRUD local y polimorfismo

`BorradorDb.kt` crea tabla borradores (id, usuarioId, granja, punto, nivel) mediante SQLiteOpenHelper. SQLite es una base relacional embebida en Android. No se usó Room para evitar introducir cambios de procesador de anotaciones/dependencias al Gradle existente. Las consultas parametrizadas aíslan los borradores por uid. Los datos permanecen al cerrar y reabrir la app. No se guardan contraseñas en SQLite. No es almacenamiento cifrado adicional de los borradores.

`BorradorRepository` aplica operaciones en Dispatchers.IO. `BorradorViewModel` expone `BorradorState`, valida con Validadores y coordina el flujo. Guardar localmente hace INSERT/UPDATE sin internet, listar hace SELECT, eliminar hace DELETE. Enviar llama al POST remoto y elimina el borrador solo tras respuesta exitosa. Si el POST falla, se conserva el borrador. Si el servidor confirma pero falla el borrado local, se avisa que no debe reenviarse. No se implementó sincronización automática ni idempotencia extremo a extremo; una respuesta HTTP perdida puede causar duplicados al reintentar.

POO: encapsulación (campos privados y métodos de Usuario), herencia (`BorradorDb : SQLiteOpenHelper`, `AuthViewModel : ViewModel`), polimorfismo (`FuenteMediciones` / `FuenteBorradores`): un ViewModel depende de un contrato, cuya implementación real puede sustituirse por un mock para pruebas. El mismo método puede ejecutar código diferente según la implementación inyectada. Esto evita acoplar la lógica al mecanismo de almacenamiento.

## 8. Recursos nativos

Cámara: `DetalleScreen` crea un archivo temporal y un URI FileProvider. ActivityResultContracts.TakePicture invoca la cámara y devuelve éxito/fracaso; se conserva el URI con rememberSaveable. La app lee bytes en IO y envía multipart a medicion-service. El backend revisa tamaño (5 MB) y firma JPG/PNG. No se implementó visualización de la foto descargada; se muestra confirmación de foto adjunta.

Notificaciones: NotificacionesAlerta crea un canal y usa NotificationManagerCompat. Android 13+ requiere POST_NOTIFICATIONS. El ViewModel emite por SharedFlow las nuevas alertas detectadas tras registro/edición/envío de borrador; AppNavigation escucha y muestra el aviso. Es notificación local, no push remota.

## 9. Pruebas y cobertura

Desde la raíz en PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:tasks --all | Select-String 'Coverage|Jacoco'
.\gradlew.bat :app:createDebugUnitTestCoverageReport
```

El último nombre depende del plugin Android; si no aparece, usa la tarea de cobertura que liste Gradle. Busca el HTML bajo app/build/reports o usa Run with Coverage en Android Studio. Mide cobertura de ViewModels, repositorios, validadores y modelo; no declares 80% sin un reporte. El proyecto ya tenía enableUnitTestCoverage. Para el backend con Maven y JDK 21: `mvn test` dentro de cada servicio (o ejecuta tests en un contenedor Maven). Dockerfile compila con `-DskipTests`, por lo que construir las imágenes no prueba la ejecución de los tests.

Se ejecutó una comprobación independiente con kotlinc y Java para Rol, EstadoCloro y Validadores: pasó. El wrapper Gradle no pudo descargar su distribución (UnknownHostException services.gradle.org). No están instalados Android SDK, Maven ni Docker en el entorno de edición. No se pudo ejecutar la app, los tests JUnit/MockK ni levantar Spring Boot. Es código de avance no certificado; comprobar build y pruebas en el equipo antes de hacer merge.

## 10. Checklist de demostración

- [ ] Crear usuario público y verificar rol OPERADOR, cerrar sesión y entrar de nuevo.
- [ ] Administrador inicial: cambiar rol de una cuenta a SUPERVISOR/CONSULTOR; reautenticar cuenta afectada.
- [ ] Consultor no puede registrar ni editar; intentar POST directo en Swagger con JWT de consultor, esperar 403.
- [ ] Operador registra y edita; supervisor puede cerrar su alerta, operador no puede cerrarla manualmente. Admin puede borrar su propia medición.
- [ ] Probar aislamiento: un usuario no puede leer medición de otro aunque conozca ID.
- [ ] Cambiar nombre/correo en perfil y reingresar; emitir código, recuperar contraseña y verificar que no se reutiliza.
- [ ] Crear medición crítica, verificar alerta, probar notificación y cámara. Cambiar nivel a normal y verificar cierre de alerta.
- [ ] Con sesión iniciada, crear/editar/consultar/eliminar borrador sin conexión; cerrar app y comprobar persistencia. Volver a conectar y enviar; validar que aparece en historial y desaparece del local.
- [ ] Ejecutar pruebas y obtener informe del 80% exigido. Ajustar tests según reporte.
- [ ] Mostrar la tarjeta de clima (API externa) en Inicio y explicar por qué usa un cliente OkHttp sin JWT.
- [ ] Generar el APK release, copiarlo a apk/ y verificar la firma.
- [ ] Completar nombres, Trello, commits propios reales y entrega AVA antes del plazo. No se modificó el repositorio remoto ni se generaron evidencias ficticias.
