# Sesiones y CSRF

## Contrato HTTP

1. React consulta GET /api/auth/me. Si recibe 401 presenta el ingreso. El botón navega a /oauth2/authorization/google. La sesión previa conserva la solicitud OIDC y el estado.
2. Spring Security OAuth2 Client procesa /login/oauth2/code/google, comprueba state, intercambia el código y verifica firma mediante JWKS, emisor, audiencia, vigencia y nonce. Se usan los atributos del ID token validado. No se solicitan permisos offline ni se llama a UserInfo. No se conserva el cliente autorizado. El contexto persistido por la aplicación contiene la cuenta local, roles y revisión, sin tokens del proveedor.
3. El ingreso válido cambia el identificador y redirige a /. El fallo invalida la sesión y redirige a /login?error=access, sin detallar qué cuenta existe. GET /api/auth/me devuelve id, username, email, roles y csrfToken con protección de caché de Spring. La interfaz muestra username local.
4. Axios conserva el valor CSRF en memoria y lo envía como X-CSRF-TOKEN sólo en POST, PUT, PATCH y DELETE. Se usa la protección CSRF de Spring con repositorio de sesión y valor enmascarado. No reutilizar un token de otra sesión ni reintentar escrituras automáticamente. Un 401 limpia estado y caché de consultas. Un 403 indica permiso o CSRF insuficiente.
5. POST /api/auth/logout con CSRF devuelve 204, invalida la sesión y elimina la cookie. La interfaz notifica el cierre a las demás pestañas con BroadcastChannel cuando esté disponible. El cierre es local. Google puede seguir conectado en el navegador.

## Límites y operación

JSESSIONID de sesión, HttpOnly, SameSite=Lax, Secure por defecto y sin Domain. El seguimiento sólo usa cookies. No existe autenticación por URL, contraseña ni Bearer. La aplicación elimina el antiguo valor user del almacenamiento local sin leerlo. Las preferencias de columnas no contienen autenticación. El backend comprueba la habilitación, revisión y roles en cada petición de sesión. Una baja, cambio o error de consulta cierra el acceso en la siguiente petición. Las operaciones ya iniciadas y los documentos descargados no se pueden revocar retroactivamente.

Expiración por 30 minutos sin peticiones. No se hace sondeo periódico para renovar la sesión. La interfaz detecta el vencimiento con la siguiente solicitud. Tomcat guarda las sesiones en memoria de una sola instancia. Reiniciar el proceso exige autenticación nueva. Antes de escalar se debe diseñar almacenamiento compartido y revisar la política de expiración.

## Traefik

Publicar sólo el host HTTPS previsto. Enrutar /api/, /oauth2/ y /login/oauth2/ al backend sin quitar prefijos. Enviar el resto a React con fallback a index.html, incluida /login. Redirigir HTTP a HTTPS en el borde. No publicar el puerto 9537 fuera de la red privada. No habilitar CORS con credenciales. Excluir de caché las respuestas privadas y callbacks.

Usar la estrategia nativa de Tomcat. TRUSTED_PROXY_REGEX por defecto es (?!) y no confía en ningún origen. Configurar sólo la IP privada exacta de Traefik, por ejemplo ^192[.]0[.]2[.]10$ como ilustración, nunca una expresión global. Filtrar tráfico hacia el backend. Traefik debe descartar cabeceras Forwarded y X-Forwarded-* aportadas por clientes no confiables y generar los valores correctos de protocolo, host e IP. No habilitar forwardedHeaders.insecure. El callback se construye con PUBLIC_URL fijo. Ensayar que los clientes directos no puedan imponer origen ni protocolo.

Registrar security.access a nivel INFO con acceso restringido. Los eventos indican éxito, denegación, revocación o cierre y, cuando corresponde, ID local. En MySQL se conservan cambios administrativos. No activar trazas HTTP, SQL con parámetros o depuración OAuth en operación. Omitir consultas de URL, cookies, cabeceras y cuerpos en logs de proxy y aplicación, especialmente el código del callback y los identificadores de causas.

Referencias de Spring Security sobre [OAuth2 Login](https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html) y [CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).
