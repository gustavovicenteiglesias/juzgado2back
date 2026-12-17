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

Connector/J usa [VERIFY_IDENTITY](https://dev.mysql.com/doc/connector-j/en/connector-j-server-authentication.html) y el almacén específico de Hikari, sin fallback ni sustitución del truststore global de Google. Ante fallo de nombre o CA detener. Ensayar renovación con ambas raíces y retirar la anterior después del cambio.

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
