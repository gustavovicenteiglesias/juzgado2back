# Etapa 5 · Google OIDC y sesiones

16 de diciembre de 2026. Ramas feature/aws-deployment sobre backend 52aa882 y frontend 9604c8d. Continúan Java 21, Spring Boot 4.2.0, Spring Security 7.2.0, MySQL 8.4.5 y JasperReports 7.1.1.

## Decisiones

Se incorporó spring-boot-starter-security-oauth2-client administrado por el BOM. Se retiraron JJWT, el filtro propio, el proveedor de contraseña, su formulario, la clave JWT y el endpoint signin. Nimbus procesa los ID tokens de OIDC dentro de Spring. Los hashes históricos quedan intactos y fuera del flujo de autenticación. Se conserva ddl-auto=none.

Google autentica mediante Authorization Code y los permisos proceden exclusivamente de la base del Juzgado. Se reutilizan users, roles y user_roles con consultas JDBC acotadas para no cargar hashes. No hay creación automática. Los usuarios sin habilitación, roles o correo verificado quedan fuera. Sólo Gmail y Workspace admiten vinculación inicial por correo previamente autorizado. Para cuentas externas se requiere vinculación administrativa previa. Ningún dominio concede permisos.

React consulta la sesión antes de resolver las rutas, muestra el nombre y las acciones por rol, protege el formulario de edición y utiliza el mismo origen para la API y el ingreso. El módulo de expedientes conserva sus contratos y reglas. No se modificó el dashboard ni se migraron datos de pagos.

## Guías de operación

- [Configuración en Google Cloud y variables](configuracion-google-cloud.md)
- [Migración, primer administrador y revocaciones](gestion-usuarios-autorizados.md)
- [Sesiones, CSRF y Traefik](seguridad-sesiones-csrf.md)
- [Matriz de endpoints](matriz-endpoints-permisos.md)

Preparar y probar primero las tablas y autorizaciones en una copia aislada. El frontend y el backend requieren cambio coordinado. Los tokens antiguos dejan de funcionar. Evitar habilitar el nuevo flujo en un entorno operativo sin validar el acceso inicial y la recuperación administrativa.

## Validación reproducible

Desde el backend con JAVA_HOME apuntando a Java 21, Python 3 y el archivo oficial de MySQL 8.4.5 extraído, ejecutar `python scripts/test_mysql84.py RUTA_MYSQL` y `python scripts/check_jar.py`. El laboratorio temporal usa loopback, sin base externa, con datos sintéticos y una adaptación del definidor de triggers exclusiva de --init-file. Sin el laboratorio Maven omite las integraciones. El proveedor de prueba genera claves RSA temporales y publica únicamente endpoints locales de intercambio y JWKS. El emisor declarado se comprueba como Google sin conectarse a Google.

La copia limpia de Git 0a0544d pasó 56 pruebas, sin omisiones ni fallos. El JAR superó el control de configuración y exclusión de JJWT y clases antiguas.

| Suite | Cantidad | Alcance |
|---|---:|---|
| EndpointSecurityTest | 27 | Matriz, CSRF, controles de pertenencia, JSON, errores JDBC y rechazo del acceso anterior |
| JasperTemplatesTest | 7 | Compilación de las siete plantillas |
| Mysql84Test | 22 | Esquema aislado, negocio, nueve rutas PDF con sesión MODERATOR, auditoría y autenticación |

Se verificaron firma, state, nonce, emisor, audiencia y expiración inválidos, cuenta desconocida, deshabilitada, externa o sin verificar, duplicación y sustitución, permisos revocados y restaurados, ADMIN con y sin CSRF, MODERATOR sin escritura, cierre y rechazo de cookie obsoleta. La prueba HTTP en Tomcat confirma atributos de cookie, rotación de ID y timeout de 1800 segundos. Sólo en esa sesión de ensayo se reduce después el intervalo a un segundo para observar el vencimiento.

En el frontend, con Node 24 y dependencias del lockfile, ejecutar `npm run lint -- --max-warnings=0` y `npm run test:security`. Este último verifica la configuración de Axios sin red, TypeScript, Vite y dist. Continúan las advertencias de tamaño del paquete Vite y de instrumentación de Mockito.

## Pendientes

Validar en navegador con cuentas de ensayo de Google, consentimiento, selección de cuenta externa, callback HTTPS, cookies, cierre en varias pestañas y redirección detrás de Traefik. Revisar el DDL real en una copia autorizada, permisos del definidor de triggers, configuración de registros, retención, rotación de secretos y recuperación del primer administrador. Actualizar la auditoría de dependencias antes de liberar. El informe de etapa 4 corresponde al árbol anterior. No hubo acceso a producción, RDS ni despliegue.
