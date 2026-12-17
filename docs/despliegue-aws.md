# Instalación futura en Ubuntu 24.04 amd64

Guía para una ventana autorizada. En esta etapa sólo se verificó el laboratorio local. No ejecutar el Compose de integración en el servidor. El repositorio backend conserva la configuración conjunta. Cada ambiente registra la pareja de commits completos en su propio archivo de variables fuera de Git. Las imágenes son locales y Compose tiene pull_policy never.

## Precondiciones

* Docker Engine y Compose v2 con BuildKit, git y keytool. Verificar capacidad de disco y [presupuesto de recursos](recursos-y-rendimiento.md) antes de construir. Preferir un constructor amd64 separado del host compartido.
* Confirmar con el administrador que Traefik 3.6 ya usa el proveedor Docker, red externa proxy, entrypoint websecure, resolver letsencrypt y redirección HTTP a HTTPS. No crear otro proxy. Reservar dominio y confirmar ausencia de routers en conflicto. Publicar sólo por el proxy. Limitar el acceso a la red Docker compartida a cargas confiables. Un par de esa red puede contactar el puerto interno. No confiar en toda la subred para forwarded.
* Restringir entrada a RDS 3306 al grupo del host. Habilitar salida necesaria a Google y resolución DNS. Confirmar reloj y filtrado de cookies, Authorization, query strings, códigos de callback y datos personales en proxy, Portainer y recolectores. No habilitar trazas HTTP detalladas.
* Validar backups, [migración](migracion-base-datos.md), [retorno](rollback.md) y aprobación visual. No mezclar ambientes ni bases de datos. Las sesiones locales requieren una sola réplica.

| Ambiente | JUZGADO_PROJECT | JUZGADO_HOST | Callback exacto del cliente web Google |
|---|---|---|---|
| ensayo | juzgado-ensayo | juzgado-test.areco.ar | https://juzgado-test.areco.ar/login/oauth2/code/google |
| produccion | juzgado-produccion | juzgado.areco.gob.ar | https://juzgado.areco.gob.ar/login/oauth2/code/google |

Registrar un cliente independiente por ambiente, sin comodines. Iniciar con /oauth2/authorization/google. El origen público proviene del dominio de Compose. Usar TRUSTED_PROXY_REGEX con la IP estable observada de Traefik en proxy, por ejemplo '^192[.]0[.]2[.]10$' sólo como ilustración. Verificar la IP después de recreaciones. El proxy debe reemplazar encabezados no confiables. Confirmar que las URL generadas sean HTTPS sin puertos internos.

## Construir una pareja aprobada

Desde un directorio con ambos repositorios hermanos, definir BACKEND_SHA y FRONTEND_SHA con los SHA completos revisados de feature/aws-deployment. Nunca usar la etiqueta latest. Ejemplo en Bash para ensayo, tras autorizar la instalación.

```bash
set -euo pipefail
docker version
docker compose version
docker network inspect proxy --format '{{.Name}}'
test "$(git -C juzgado2back rev-parse "$BACKEND_SHA^{commit}")" = "$BACKEND_SHA"
test "$(git -C juzgadoFront2026 rev-parse "$FRONTEND_SHA^{commit}")" = "$FRONTEND_SHA"
git -C juzgado2back archive "$BACKEND_SHA" | docker build --platform linux/amd64 --target production -t "juzgado-api:$BACKEND_SHA" -
git -C juzgadoFront2026 archive "$FRONTEND_SHA" | docker build --platform linux/amd64 -t "juzgado-web:$FRONTEND_SHA" -
docker image inspect --format '{{.Id}} {{.Architecture}} {{.Config.User}}' "juzgado-api:$BACKEND_SHA" "juzgado-web:$FRONTEND_SHA"
base=/opt/apps/juzgado/ensayo
release="$base/releases/$BACKEND_SHA-$FRONTEND_SHA"
install -d -m 0750 "$release"
install -d -m 0700 "$base/secrets"
git -C juzgado2back archive "$BACKEND_SHA" compose.yaml deploy/rds.properties .env.example | tar xf - -C "$release"
cd "$release"
test ! -e release.env
install -m 0600 .env.example release.env
```

Usar un operador autorizado con permisos en /opt/apps/juzgado. Si el constructor es externo transferir sólo las dos imágenes finales mediante docker save, canal protegido, checksum y docker load. Comprobar IDs en destino. No sobrescribir etiquetas ya promovidas. Mantener el manifiesto de cada pareja. Rellenar release.env desde el ejemplo con ambos SHA, grupo de variables del ambiente, DNS nativo RDS sin puerto, nombre de base, usuario de ejecución y ruta absoluta de secretos. Revisar variables heredadas del shell que tienen precedencia.

## Secretos y TLS

Provisionar DB_PASSWORD, GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET y RDS_STORE_PASSWORD como archivos individuales sin comillas ni salto final, fuera del repositorio. Crear también rds.p12. Los [secretos de Compose](https://docs.docker.com/compose/how-tos/use-secrets/) se montan en /run/secrets y Spring los lee por configtree. Los archivos locales requieren protección en disco y backups. Dar lectura sólo al UID 10001 dentro del contenedor y al administrador. En Docker rootful sin remapeo usar propietario 10001 y modo 0400 para los cinco archivos, con directorio padre privado del operador. Verificar permisos reales si hay user namespaces. Al rotar, recrear la API.

Validar la raíz correspondiente a región e instancia según la [guía TLS de RDS](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/UsingWithRDS.SSL.html). Verificar procedencia y huella por canal oficial. Importar cada raíz autorizada por separado con alias único, sin claves privadas, hojas ni intermedias. Desde la carpeta segura, antes de restringir la lectura, usar un archivo PEM de una sola raíz y una contraseña nueva gestionada externamente.

```bash
umask 077
keytool -printcert -file "$ROOT_PEM"
keytool -importcert -alias "$CA_ID" -file "$ROOT_PEM" -keystore rds.p12 -storetype PKCS12 -storepass:file RDS_STORE_PASSWORD
keytool -list -keystore rds.p12 -storetype PKCS12 -storepass:file RDS_STORE_PASSWORD
```

Connector/J usa [VERIFY_IDENTITY](https://dev.mysql.com/doc/connector-j/en/connector-j-server-authentication.html) y el almacén específico de Connector/J, sin fallback ni sustitución del truststore global de Google. Ante fallo de nombre o CA detener. Ensayar renovación con ambas raíces y retirar la anterior después del cambio.

## Corrección de ensayo del 17/12/2026

### TLS de RDS y eliminación del secreto de los logs

Tratar la contraseña del PKCS12 incluida en la URL anterior como expuesta. Restringir acceso a logs del contenedor, agregadores, exportaciones y copias. Coordinar con el responsable la preservación de evidencia y el saneamiento según retención. Preparar un PKCS12 nuevo con las raíces verificadas y una contraseña distinta y exclusiva. Si hubo reutilización, evaluar y rotar también los secretos afectados. No es necesario sustituir una CA pública por la exposición de la contraseña del almacén de confianza. No compartir logs históricos sin depurar.

Con el JAR de 3d2241c, MySQL 8.4.5 local y la misma raíz de laboratorio, el archivo original funcionó sin variables Hikari. Añadir sólo `SPRING_DATASOURCE_HIKARI_CONNECTION_TIMEOUT` reprodujo el error «no X.509 Trust Manager was found». El binder de Spring Boot 4.2.0 intenta resolver la propiedad anidada `spring.datasource.hikari.connection` e invoca `HikariDataSource.getConnection()` durante la configuración, antes de completar los parámetros del truststore. Con fallback desactivado, Connector/J no puede inicializar la validación en esa conexión. Cambiar a `SPRING_DATASOURCE_HIKARI_CONNECTIONTIMEOUT` permitió conectar incluso con el JAR original. [Spring Boot documenta](https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.typesafe-configuration-properties.relaxed-binding.environment-variables) que los puntos se convierten en guiones bajos y los guiones se eliminan.

Para la próxima intervención manual de ensayo, seguir estos pasos.

1. Promover juntos la imagen backend corregida, compose.yaml y deploy/rds.properties. Conservar el SHA del frontend vigente. Quitar la sobreescritura provisional de spring.datasource.url y cualquier parámetro de contraseña en DB_URL, ficheros auxiliares, variables del stack o argumentos JVM. No usar el release anterior con la URL insegura como rollback.
2. Verificar APP_RDS_ENABLED=true, la importación configtree y el montaje de rds.properties actualizado. Este archivo sólo indica la ruta absoluta de rds.p12. Verificar lectura del almacén y los secretos por UID 10001 sin imprimirlos. RDS_STORE_PASSWORD se lee de /run/secrets. Evitar que queden variables manuales de Hikari con separadores extra en el stack. El Compose usa los sufijos MAXIMUMPOOLSIZE, MINIMUMIDLE, CONNECTIONTIMEOUT, VALIDATIONTIMEOUT y MAXLIFETIME.
3. Usar exclusivamente la URL generada por Compose con DNS nativo, puerto 3306, nombre de base alfanumérico con guion o guion bajo, sslMode=VERIFY_IDENTITY, connectionTimeZone=UTC y fallbackToSystemTrustStore=false, en ese orden. La configuración de RDS rechaza parámetros adicionales. Los límites se enlazan primero a HikariConfig, sin abrir conexiones. Las tres propiedades exactas trustCertificateKeyStoreUrl, trustCertificateKeyStoreType y trustCertificateKeyStorePassword se pasan por JDBC al driver. La contraseña no viaja en la URL, en las propiedades de diagnóstico de Hikari ni en el truststore global de Java.
4. Validar con `docker compose --env-file release.env -f compose.yaml config -q`. Tras la recreación manual autorizada, comprobar apertura del pool, consulta real de lectura y TLS en el servidor. Confirmar que los logs nuevos no contienen el nombre del parámetro sensible ni valores de prueba. El endpoint público de salud por sí solo no verifica la base. No activar TRACE, depuración HTTP o volcados de configuración.

### Diagnóstico seguro de Google OIDC

El flujo conserva sesión local, cookie Secure/HttpOnly/SameSite=Lax, state, nonce, validación de firma, emisor, audiencia y expiración. El proveedor de Spring usa client_secret_basic, admitido por [Google](https://developers.google.com/identity/openid-connect/openid-connect). Se fija el endpoint anunciado https://oauth2.googleapis.com/token en lugar de la ruta anterior del proveedor predeterminado. El issuer sigue siendo https://accounts.google.com. No se hace una llamada adicional a UserInfo. Mantener el truststore del sistema para HTTPS de Google.

Comprobar un cliente web del mismo ambiente, la pareja ID y secreto del mismo cliente, el callback exacto de la tabla y salida DNS/HTTPS desde la API hacia oauth2.googleapis.com y www.googleapis.com para el intercambio y las claves públicas. Confirmar también hora UTC sincronizada, cuenta de prueba habilitada en Google si corresponde y que Traefik entregue el callback al backend. No deshabilitar validaciones, reproducir callbacks, copiar códigos ni capturar cookies.

En una sesión de navegador nueva iniciar desde /oauth2/authorization/google una sola vez. El navegador recibe el mismo error genérico. Para aislar eventos nuevos en el host autorizado, filtrar desde el inicio de la prueba sin mostrar el resto del log.

```bash
docker compose --env-file release.env -f compose.yaml logs --since 2m --no-log-prefix juzgado-api |
  grep -oE 'oidc_denied phase=[A-Za-z0-9_]+( [a-z_]+=[A-Za-z0-9_]+)+'
```

| Señal | Interpretación y próximo control |
|---|---|
| session_state, authorization_request_not_found | La solicitud guardada falta o no coincide. Revisar session y cookie, redirecciones entre dominios, expiración, reinicios, varias réplicas o inicios simultáneos en pestañas. |
| authorization, access_denied | Revisar consentimiento, elegibilidad de la cuenta y políticas del cliente en Google. |
| client, client_registration_not_found | Revisar registro google y ruta del callback. |
| token_exchange, invalid_client o nested_error=invalid_client | Verificar pareja ID y secreto, versión del montaje y caracteres sobrantes. Un 401 puede llegar envuelto como invalid_token_response. |
| token_exchange, invalid_grant | Iniciar flujo nuevo y verificar callback, cliente y vigencia o reutilización del código. |
| invalid_token_response y raíz de red o TLS | Revisar DNS, salida, proxy y confianza de la JVM. No aplicar el almacén específico de RDS a Google. |
| id_token, invalid_id_token | JwtValidationException orienta a emisor, audiencia o tiempo. BadJWSException orienta a firma. Revisar JWKS y conectividad si la causa es de red. |
| id_token, invalid_nonce | Revisar continuidad del inicio de sesión y pestañas concurrentes. No omitir nonce. |
| login_denied en lugar de oidc_denied | La validación de Google terminó. Recién entonces revisar habilitación, vínculo local y permisos. |

exception, cause y root contienen sólo tipos de excepción. http_status=0 significa que la excepción no expuso un estado HTTP. session y cookie son indicadores booleanos observados al fallar. Los códigos no reconocidos se sustituyen por other. No se imprimen mensajes, trazas, respuestas del proveedor, URLs, identificadores de sesión ni claims. En un 401 del intercambio sólo se admite un código del catálogo extraído de un JSON acotado. Sin evidencia del callback de ensayo no se atribuye una causa concreta al fallo de Google.

### Regresión local

Con el laboratorio de [etapa 8](etapa8-dockerizacion.md), reconstruir tests y api antes de ejecutar la suite sobre MySQL sintético nuevo. Las 74 pruebas cubren los 63 casos anteriores, errores 400 y 401 de intercambio, sesión ausente, state, nonce, firma, código hostil, secreto con caracteres reservados, URL insegura, almacén ausente y carga de límites sin conexión anticipada. Adicionalmente se verificó en Linux el JAR contra MySQL TLS con raíz privada de laboratorio, nombre correcto y nombre incorrecto. El segundo fue rechazado. No se usaron credenciales ni infraestructura de ensayo.

## Arranque y aceptación

Desde el release ya configurado, después de completar los controles previos, ejecutar lo siguiente. Portainer puede observar el proyecto del host. Evitar desplegar una segunda copia como stack o pegar secretos en la interfaz.

```bash
dc() { docker compose --env-file release.env -f compose.yaml "$@"; }
dc config -q
dc up -d --no-build --pull never --wait --wait-timeout 180
dc ps
docker stats --no-stream $(dc ps -q)
```

Las [reglas de Traefik](https://doc.traefik.io/traefik/v3.6/reference/routing-configuration/other-providers/docker/) usan prioridad 200 para /api, /oauth2 y /login/oauth2 y sus subrutas, y 10 para la SPA. Sin publicar puertos. Confirmar certificado y host desde el navegador, /healthz y /api/test/all con 200, dashboard anónimo con 401, OIDC, dominios de redirección, cookie Secure HttpOnly SameSite=Lax, POST sin CSRF con 403, permisos por rol, informes y salida. No confundir healthcheck de proceso con prueba de RDS o Google. Vigilar errores, pool, pausas, CPU, memoria y reinicios. Ante fallo seguir rollback.md.
