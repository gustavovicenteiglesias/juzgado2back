# Etapa 4 · Spring Boot 4 y JasperReports 7

16 de diciembre de 2026 · Rama feature/aws-deployment. Backend desde a434ab1 y frontend desde 9604c8d. Esta revisión reemplaza las versiones y los bloqueos por soporte y avisos consignados en la etapa 3. No autoriza por sí sola la publicación.

## Resultado

Pasaron las 39 pruebas originales y una nueva para el contrato JSON. Los nueve pares de PDF sintéticos coinciden al renderizarse en el mismo entorno. La auditoría de dependencias ya no reproduce los cinco avisos anteriores en la nueva plataforma. La instalación Linux de referencia necesita resolver la disponibilidad de Arial antes de operar.

| Componente | Anterior | Selección |
|---|---|---|
| Java y Maven | 21 y 3.9.14 | Se mantienen |
| Spring Boot | 3.5.16 | 4.2.0 |
| Spring Framework | 6.2.19 | 7.1.0 |
| Spring Security | 6.5.11 | 7.2.0 |
| Spring Data JPA | 3.5.13 | 4.2.0 |
| Hibernate ORM | 6.6.59.Final | 7.4.15.Final |
| Jakarta Persistence | 3.1 | 3.2.0 |
| Tomcat | 10.1.63 | 11.0.27 |
| Jackson para HTTP | 2.22.4 | 3.1.8 |
| JJWT | 0.13.0 | 0.13.0 |
| MySQL Connector/J | 26.10.0 | 26.10.0 |
| JasperReports | 6.21.5 | 7.1.1 |

Se seleccionó [Spring Boot 4.2.0, publicado el 19 de noviembre de 2026](https://spring.io/blog/2026/11/19/spring-boot-4-2-0-available-now/), con [soporte comunitario vigente](https://spring.io/support-policy/) y [compatibilidad oficial con Java 21](https://docs.spring.io/spring-boot/system-requirements.html). Se verificaron el [BOM publicado en Maven Central](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.2.0/spring-boot-dependencies-4.2.0.pom) y las coordenadas resueltas. Se eliminaron las sobrescrituras de Tomcat, Hibernate, Jackson y Connector/J. Se usan starters MVC, MVC Test y Security Test de la nueva generación. Jasper y JJWT conservan versiones explícitas.

## Contratos y seguridad

- Spring MVC usa Jackson 3 y las pruebas inyectan tools.jackson.databind.ObjectMapper. Las anotaciones de com.fasterxml.jackson.annotation se mantienen. Jasper y jjwt-jackson usan Jackson 2.21.8 en sus paquetes separados, gestionado por el BOM. No se registró otro convertidor REST. Véase la [guía de migración de Spring](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide).
- El primer ensayo devolvió una hora UTC en fecha. Se corrigió mediante JsonFormat en fecha, fechaResolucion y fecha_pago para conservar yyyy-MM-dd. Se comprobó el día bisiesto y que valor siga siendo texto y unidadValor y valor_cuota continúen siendo números. No se cambiaron fórmulas, redondeos ni reglas de cuotas.
- Se ajustaron respuestas 500 sin cuerpo al constructor de Spring 7. Se conservan las rutas históricas, incluida /api/infraciones. Los casos de error se ejercitan tanto con MockMvc como por HTTP local.
- Se conserva la [matriz aprobada](matriz-endpoints-permisos.md). ADMIN lee, obtiene PDF y escribe. MODERATOR lee y obtiene PDF, incluidos recibos. USER y PRENSA no acceden a expedientes. POST /api/auth/signin y GET /api/test/all siguen siendo las únicas operaciones públicas. La denegación predeterminada y el bloqueo de signup se mantienen. La comprobación de pertenencia de convenio, cuota y recibo sigue activa.
- Continúan BCrypt, Bearer HS512, verificación de expiración y recarga de permisos desde la base. Se comprobó que un JWT deja de habilitar la lectura cuando se revoca el rol. No se modificó el mecanismo del cliente ni se implementó OIDC.

## Pruebas y reproducción

| Verificación | Resultado |
|---|---|
| Referencia Spring 3.5 y Jasper 6 sobre esquema fijo | 39 de 39 |
| EndpointSecurityTest | 27 de 27, incluido nuevo caso de serialización |
| JasperTemplatesTest | 7 de 7 |
| Mysql84Test | 6 de 6, incluidos HTTP local, persistencia, JWT, PDF y conexiones |
| Total final | 40 de 40, sin omisiones |
| Frontend 9604c8d | ESLint con tolerancia cero, TypeScript, Vite y revisión de dist aprobados |
| Auditoría | OSV sin avisos para las coordenadas revisadas. npm audit completo y --omit=dev sin avisos |

Ejecutar la [suite MySQL aislada](compatibilidad-mysql84.md) con Java 21 y revisar el JAR con python scripts/check_jar.py. Un verify sin el ejecutor omite la integración. En el frontend usar el lockfile con npm ci --ignore-scripts, fijar VITE_API_URL=/api en el entorno de prueba y ejecutar npm run lint -- --max-warnings=0 y npm run test:security. Se conservó el frontend sin cambios. Persiste la advertencia de Vite sobre el JS principal de 734,79 kB minificado. La compilación Java informa API obsoleta en los mapeos de fecha y la JVM advierte de instrumentación dinámica de pruebas. Planificar la revisión de Temporal y Mockito al actualizar el JDK.

## Trazabilidad y decisiones

- 43d44be y 7a38a35 preparan las referencias, completan el dato de acto resolutorio y fijan la base sintética. Usar los PDF finales de la carpeta antes.
- 9ade3ab actualiza Spring y Jackson. c9db16a migra las plantillas y añade el diagnóstico de fuentes. 3b1bff5 contiene la comparación final.
- Revisar la [auditoría de dependencias](auditoria-dependencias-final.md) y la [comparación de documentos](migracion-jasperreports7.md) antes del siguiente cambio.
- Antes del corte faltan confirmar licencia y provisión de fuentes, validar impresión y esquema histórico, revisar permisos sobre datos reales en un entorno autorizado y completar la [rotación de credenciales](rotacion-credenciales.md). No hubo pruebas en un navegador contra el servidor real, acceso a producción o RDS, cambios de datos existentes ni despliegue.
