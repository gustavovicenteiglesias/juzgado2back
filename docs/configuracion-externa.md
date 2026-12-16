# Configuración externa

Etapa 5 · Usar los .env.example de cada proyecto como inventario. No copiar credenciales existentes al repositorio ni a variables del frontend.

| Backend | Requisito |
|---|---|
| DB_URL | URL JDBC de MySQL sin usuario ni contraseña. Usar solo un origen aislado para pruebas |
| DB_USERNAME | Cuenta de aplicación con privilegios mínimos |
| DB_PASSWORD | Secreto externo de esa cuenta |
| GOOGLE_CLIENT_ID y GOOGLE_CLIENT_SECRET | Cliente web de Google del ambiente, sólo en el servidor |
| PUBLIC_URL | Origen público sin barra final |
| SESSION_TIMEOUT y SESSION_SECURE | Por defecto 30m y true |
| TRUSTED_PROXY_REGEX | Sólo Traefik, por defecto no se confía en proxies |

Usar Java 21, puerto 9537 y ddl-auto=none. No configurar JWT_SECRET ni VITE_API_URL. El frontend usa rutas relativas. Mantener secretos fuera del repositorio y del proceso de construcción del frontend.

Consultar [Google Cloud](configuracion-google-cloud.md), [sesiones y proxy](seguridad-sesiones-csrf.md) y [pruebas aisladas](etapa5-google-oidc.md).
