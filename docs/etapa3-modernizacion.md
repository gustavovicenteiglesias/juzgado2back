# Etapa 3 · Modernización tecnológica

16/12/2026 · Resultado apto para continuar ensayos aislados. **Publicación bloqueada hasta resolver soporte, alertas de dependencias y validaciones pendientes.** Se usó Boot 3.5.16 pública con aprobación expresa para esta etapa. Se conservaron las ramas main.

| Proyecto | Base de feature/aws-deployment | Commits de implementación |
|---|---|---|
| juzgado2back | e6a07cd | 7aca76f Java y Spring, 1fc8df6 reportes, f70dc79 tratamiento de errores, c1c4266 persistencia y pruebas |
| juzgadoFront2026 | 46b1b83 | 9604c8d tipos, formularios y ESLint |

## Cambios y compatibilidad

- El backend compila para Java 21 con Maven 3.9.14. Se modernizaron Spring Data JPA, Hibernate, el conector, validación y seguridad. Las anotaciones de persistencia, servlet, transacción y validación usan Jakarta. DataSource y criptografía siguen en javax por pertenecer al JDK. La configuración de esta etapa reemplaza la instrucción anterior de compilar con Java 17.
- SecurityFilterChain aplica la [matriz aprobada](matriz-endpoints-permisos.md). ADMIN lee, descarga PDF y escribe. MODERATOR lee y descarga PDF incluidos recibos. USER y PRENSA no acceden a expedientes. Solo POST /api/auth/signin y GET /api/test/all son públicos. Se mantiene denegación por defecto, sin registro. Se permite el despacho interno de errores para conservar los códigos HTTP. La llamada externa directa a /error continúa protegida.
- Se conservan BCrypt, token Bearer, plazo de 24 h, identidad de usuario y carga de roles actuales. JJWT verifica firma HS512, expiración y sujeto antes de consultar al usuario. La clave se recibe externamente con el requisito de la etapa 2. No se migraron sesiones ni se incorporó Google OIDC. CSRF sigue desactivado para la API sin sesión. Revisarlo al introducir cookies.
- Se mantuvieron /api/infraciones, métodos, formato de paginación y campos del cliente. No se cambiaron reglas contables, generación de cuotas ni historial. Hibernate no actualiza el esquema de la aplicación. La prueba utiliza una base efímera independiente. No se tocó RDS, DonWeb ni AWS.
- El cliente conserva React, TypeScript, Vite y dependencias de la etapa 2. Se separó el componente proveedor del contexto para Fast Refresh sin cambiar el almacenamiento, login ni política de acceso. Se compartieron tipos de formularios, se eliminaron any innecesarios y se inicializaron filtros desde la URL. El editor de convenio se reinicializa al cambiar expediente, valor de referencia o convenio. No se modificó el dashboard ni se desactivaron reglas ESLint.

## Verificación

| Control | Resultado |
|---|---|
| EndpointSecurityTest | 26 pruebas, incluidas las 25 anteriores y el cierre de la conexión ante un fallo SQL simulado |
| JasperTemplatesTest | 7 compilaciones JRXML en Java 21 |
| Mysql84Test | 6 pruebas integradas sobre MySQL Community 8.4.5, con persistencia, JWT y BCrypt, HTTP local, JSON y generación de PDF |
| Total con la instancia temporal | 39 aprobadas, 0 fallos, 0 errores y 0 omisiones |
| Maven verify y control de JAR | Empaquetado correcto. Sin Log4j, objetos .jasper antiguos ni material privado detectado por scripts/check_jar.py |
| npm run lint -- --max-warnings=0 | 0 errores y 0 advertencias frente a los 11 errores y 2 advertencias de etapa 2 |
| npm run test:security | TypeScript, Vite y revisión de dist aprobados. Vite advierte un archivo JS principal de 734,79 kB minificado |
| Auditoría | npm audit sin avisos. OSV informó cinco avisos pendientes en tres bibliotecas Maven |

Se usó una clave de ensayo aleatoria, credenciales efímeras y datos sintéticos. Los controles de patrones no prueban la ausencia absoluta de secretos ni cubren el historial anterior. No se probaron datos históricos, navegador extremo a extremo, certificados de RDS, entorno Linux ni impresión física.

## Reproducción y decisiones

Usar el ejecutor de [MySQL 8.4.5](compatibilidad-mysql84.md) para la suite completa. Un verify sin base de ensayo omite las pruebas integradas. Ejecutar npm ci con el lockfile, apuntar VITE_API_URL a /api y ejecutar lint y test:security. No iniciar un cliente conectado a la configuración anterior.

1. Resolver la continuidad de soporte y los avisos en [dependencias y versiones](dependencias-y-versiones.md). Decidir entre soporte comercial del conjunto 3.5 y migración separada a una línea mayor.
2. Convertir los JRXML en ensayo a una versión corregida y realizar [validación visual de JasperReports](validacion-jasperreports.md). Confirmar el escudo local, tipografías y convenios sin cuotas.
3. Contrastar el esquema físico en una restauración autorizada, preservar importes e historial y aprobar cualquier SQL explícito. No ejecutar cambios automáticos ni asumir que el esquema nuevo equivale al anterior.
4. Mantener pendiente la [rotación de credenciales](rotacion-credenciales.md) de la etapa 2. Planificar OIDC aparte.
