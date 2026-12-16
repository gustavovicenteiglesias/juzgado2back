# Matriz de endpoints y permisos

Etapa 7 · 16/12/2026 · Rutas completas de los controladores de aplicación. ADMIN, MODERATOR, USER y PRENSA representan las autoridades almacenadas con prefijo ROLE_. La política se aplica en security/WebSecurityConfig.java antes de entrar a los controladores. No se usa el rol que envía el navegador.

| Método | Ruta | Clasificación y roles |
|---|---|---|
| GET | /oauth2/authorization/google | Inicio público de OIDC |
| GET | /login/oauth2/code/google | Retorno de Google con estado de sesión y validación OIDC |
| GET | /api/auth/me | Sesión vigente, datos locales y CSRF |
| POST | /api/auth/logout | Sesión vigente y CSRF, invalida la sesión |
| GET | /api/dashboard | Indicadores agregados, ADMIN o MODERATOR |
| GET | /api/dashboard/opciones | Catálogos controlados, ADMIN o MODERATOR |
| GET | /api/dashboard/expedientes | IDs paginados, ADMIN o MODERATOR |
| GET | /api/dashboard/excel | XLSX agregado, ADMIN o MODERATOR |
| GET | /api/test/all | Pública, texto de prueba |
| GET | /api/test/user | Autenticada, USER, MODERATOR o ADMIN |
| GET | /api/test/mod | Autenticada, MODERATOR |
| GET | /api/test/prensa | Autenticada, PRENSA |
| GET | /api/test/admin | Administrativa, ADMIN |
| GET | /api/infraciones | Lectura interna, ADMIN o MODERATOR |
| GET | /api/infraciones/{id} | Lectura interna, ADMIN o MODERATOR |
| GET | /api/entregas | Catálogo interno, ADMIN o MODERATOR |
| GET | /api/entregas/{id} | Catálogo interno, ADMIN o MODERATOR |
| POST | /api/infraciones | Administrativa, ADMIN |
| PUT | /api/infraciones/{id} | Administrativa, ADMIN. Incluye guardar estado y recibo de cuotas |
| DELETE | /api/infraciones/{id} | Administrativa, ADMIN |
| PUT | /api/infraciones/{id}/entrega | Administrativa, ADMIN |
| POST | /api/infraciones/{id}/convenio | Administrativa, ADMIN |
| DELETE | /api/infraciones/{id}/convenio | Administrativa, ADMIN |
| GET | /api/portada/{id} | PDF interno, ADMIN o MODERATOR |
| GET | /api/cedula/{id} | PDF interno, ADMIN o MODERATOR |
| GET | /api/cedulatitular/{id} | PDF interno, ADMIN o MODERATOR |
| GET | /api/oficio/{id} | PDF interno, ADMIN o MODERATOR |
| GET | /api/convenio/{id} | PDF interno, ADMIN o MODERATOR |
| GET | /api/recibo/{id} | PDF interno, ADMIN o MODERATOR |
| GET | /api/recibocuotas/{id} | PDF interno, ADMIN o MODERATOR |
| GET | /api/recibocuotas/{id}/{cuotaId} | PDF interno, ADMIN o MODERATOR. Se verifica la relación entre cuota y causa |
| GET | /api/reciboanticipo/{id} | PDF interno, ADMIN o MODERATOR |

### Operaciones cerradas

| Método | Ruta | Resultado |
|---|---|---|
| POST | /api/auth/signin | Retirado, sin autenticación por contraseña ni JWT |
| POST | /api/auth/signup | Controlador y DTO de alta retirados, acceso denegado incluso a ADMIN |
| GET | /api/sortedtutorials, /api/tutorials, /api/tutorials/published, /api/tutorials/{id} | Ejemplos retirados y rutas denegadas |
| POST | /api/tutorials | Bloqueado |
| PUT | /api/tutorials/{id} | Bloqueado |
| DELETE | /api/tutorials, /api/tutorials/{id} | Bloqueados, incluido borrado masivo |

Sin controladores propios de administración de usuarios, anulación o pago independiente. No se habilitaron permisos globales para rutas futuras. El registro de cuotas pasa por el PUT general. No se agregó una regla de caja nueva. Origen único, sin CORS permisivo. No se autoriza OPTIONS de forma general. Los métodos y rutas no listados quedan cerrados. La URL histórica de la API conserva la grafía infraciones.

**Resultados** · Sin autenticación válida en operación protegida, 401. Con rol insuficiente, 403. La API no permite registrar usuarios ni modificar roles. La sesión se contrasta con la base local en cada solicitud. Las escrituras requieren CSRF, incluida la salida. Las restricciones de método existentes en TestController se mantienen.

**Control por objeto** · El PUT general exige concordancia del ID del cuerpo si viene informado y del convenio con el expediente recuperado. Verifica el conjunto completo de IDs de cuotas antes de guardar. Rechaza sustitución, duplicados, omisiones o anexar cuotas de otra causa. Crear convenio requiere IDs nuevos sin asignar. Las entregas deben existir en el catálogo antes de modificar el vínculo. Los DELETE operan sobre el padre cargado. El PDF individual conserva la comprobación de pertenencia y devuelve 404 si no coincide.

**Alcance confirmado** · MODERATOR conserva la lectura de expedientes y la descarga de PDF, incluidos los recibos. Solo ADMIN puede modificar datos de negocio. La única operación pública de /api es GET /api/test/all. El inicio y retorno OIDC se atienden fuera de /api. No se habilita acceso anónimo a expedientes.

**Alcance por expediente** · ADMIN y MODERATOR tienen lectura municipal completa. El modelo revisado no contiene asignación de causas por usuario, oficina o jurisdicción. Si se exige ese aislamiento hay que definir una relación y aplicarla también en búsquedas, descargas y escrituras.
