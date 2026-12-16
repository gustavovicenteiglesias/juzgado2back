# Google Cloud y origen público

## Configuración por ambiente

Crear en el futuro un proyecto o cliente independiente para cada ambiente en Google Auth Platform. Configurar marca, soporte, audiencia y contactos institucionales. Si se necesitan cuentas externas, configurar audiencia externa y limitar los usuarios de prueba durante el ensayo. Una audiencia interna limita el acceso a Workspace. La lista de prueba de Google y los permisos del Juzgado se administran por separado.

En Clientes elegir aplicación web. Registrar las URI exactas de redirección autorizadas, sin comodines ni barra final. No se necesita cliente JavaScript. El intercambio del código se realiza en el servidor. En Acceso a datos limitar los permisos a openid, email y profile. No habilitar APIs de Gmail ni Drive. Consultar la [guía OIDC de Google](https://developers.google.com/identity/openid-connect/openid-connect).

| Ambiente | PUBLIC_URL | Callback autorizado | SESSION_SECURE |
|---|---|---|---|
| Desarrollo | http://localhost:5173 | http://localhost:5173/login/oauth2/code/google | false sólo en loopback |
| Ensayo | origen HTTPS de ensayo por confirmar | ese origen seguido de /login/oauth2/code/google | true |
| Producción prevista | https://juzgado.areco.gob.ar | https://juzgado.areco.gob.ar/login/oauth2/code/google | true |

Mantener el mismo nombre de host durante todo el flujo. En desarrollo Vite reenvía /api/, /oauth2/ y /login/oauth2/ al backend local en 127.0.0.1 puerto 9537. Restringir también el backend a loopback con SERVER_ADDRESS=127.0.0.1. La URL de origen no incluye ruta, credenciales, consulta ni fragmento. Con HTTPS se exige cookie segura. No se crearon clientes ni se configuraron credenciales reales.

## Variables del proceso Java

- GOOGLE_CLIENT_ID y GOOGLE_CLIENT_SECRET del cliente web correspondiente, desde el gestor de secretos del ambiente.
- DB_URL, DB_USERNAME y DB_PASSWORD para MySQL. Separar las credenciales de administración de las de ejecución.
- PUBLIC_URL según la tabla, SESSION_TIMEOUT por defecto 30m, SESSION_SECURE por defecto true y TRUSTED_PROXY_REGEX según la [guía de sesiones](seguridad-sesiones-csrf.md).

Spring recibe las variables del proceso. El archivo .env.example es un inventario sin secretos. No se lee automáticamente. No usar prefijos VITE_ para credenciales ni incluirlas en repositorios, URLs o registros. Reiniciar tras una rotación y repetir el ingreso. El frontend usa rutas relativas y no requiere variables.

## Antes de habilitar un ambiente

Validar el dominio, certificados, políticas de privacidad y requisitos de publicación aplicables en Google. Probar con un navegador el consentimiento, selección de cuenta, cancelación y regreso al origen correcto. Verificar la redirección exacta, cookies, acceso por rol, permisos revocados, cierre y reingreso con otra cuenta. Usar únicamente usuarios de ensayo autorizados. Comprobar que Google no ofrezca permisos adicionales.
