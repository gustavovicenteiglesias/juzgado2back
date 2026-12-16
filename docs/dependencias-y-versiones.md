# Dependencias y versiones de la etapa 3

Revisión del 16/12/2026. **Uso autorizado para ensayo. Antes de producción hace falta una línea con soporte y remediar los avisos pendientes.** Spring declaró [3.5.16 como última versión comunitaria de Boot 3.5](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/). Se eligió por indicación expresa, dentro de los [requisitos de Java compatibles](https://docs.spring.io/spring-boot/3.5/system-requirements.html). Maven Central no ofrecía una versión pública 3.5 posterior.

| Componente | Etapa 2 | Etapa 3 |
|---|---|---|
| Java | Destino 8, ensayos con JDK 17 | Compilación release 21, Temurin 21.0.12.1 |
| Maven del wrapper | 3.6.3 | 3.9.14 |
| Spring Boot | 2.2.6.RELEASE | 3.5.16 |
| Spring Framework | 5.2.5.RELEASE | 6.2.19 |
| Spring Security | 5.2.2.RELEASE | 6.5.11 |
| Spring Data JPA | Starter Boot 2.2.6 | 3.5.13 |
| Hibernate ORM | 5.4.12.Final | 6.6.59.Final |
| HikariCP | 3.4.2 | 6.3.3 |
| MySQL Connector/J | 8.0.19 | 26.10.0 |
| JJWT | 0.9.1 | 0.13.0, API, implementación y Jackson |
| JasperReports | 6.7.0 | 6.21.5 |
| Exportador PDF | iText 2.1.7 | OpenPDF 1.3.32 transitivo |
| SLF4J con JUL | 1.7.30 | 2.0.18 |
| Lombok | 1.18.30 | 1.18.46, solo compilación |
| React, TypeScript y Vite | 19.2.3, 5.9.3 y 7.3.8 | Sin cambios |

Se eliminaron dependencias explícitas antiguas de iText, jcabi-log y Jansi. El starter de validación incluye el proveedor Jakarta. Se conservó SLF4J con java.util.logging. Se prefirió el BOM de Boot con excepciones acotadas para Connector/J, Hibernate, Tomcat y Jackson. [Connector/J 26.10 admite MySQL 8.4](https://dev.mysql.com/doc/connector-j/en/connector-j-versions.html). La [API actual de JJWT](https://github.com/jwtk/jjwt/releases) permite restringir el algoritmo de verificación y reutilizar el analizador.

## Auditoría de componentes Maven

Se generó el árbol resuelto con Maven dependency:tree, sin filtro de alcance. Se enviaron a OSV únicamente las 109 coordenadas públicas de bibliotecas directas y transitivas, incluidas las de prueba y compilación. Se excluyó el proyecto raíz. Se repitió la consulta tras los ajustes. No incluye complementos de construcción, JDK, sistema operativo ni análisis de alcanzabilidad. La disponibilidad de avisos puede cambiar.

El primer árbol de Boot 3.5.16 dio siete avisos para Tomcat embebido 10.1.55, dos para Jackson Core y nueve para Databind 2.21.4. Tomcat 10.1.63 y Jackson BOM 2.22.4 dejaron de figurar en la segunda consulta. Hibernate pasó del parche 6.6.53.Final al 6.6.59.Final en la misma rama. npm audit del frontend devolvió cero vulnerabilidades.

### Cinco avisos vigentes en tres bibliotecas

| Componente | Avisos y evaluación | Acción requerida |
|---|---|---|
| spring-web 6.2.19 | [CVE-2026-59281](https://spring.io/security/cve-2026-59281/), EscapedErrors | No se observó ese mecanismo de vistas en los controladores REST. Actualizar el conjunto de Spring |
| spring-webmvc 6.2.19 | [CVE-2026-47890](https://spring.io/security/cve-2026-47890/), fragmentos SSE, y [CVE-2026-47884](https://spring.io/security/cve-2026-47884/), XsltView | No se identificaron esas vistas ni emisión SSE. Verificar nuevamente al cambiar la aplicación |
| JasperReports 6.21.5 | Deserialización de datos no confiables, [CVE-2025-10492](https://github.com/advisories/GHSA-7c3f-cg9x-f3gr) y [CVE-2026-6009](https://github.com/advisories/GHSA-9wxq-mwqw-8hhg) | Solo se compilan JRXML empaquetados de nombres fijos. No habilitar cargas externas. Migrar a una línea corregida y probar el diseño antes de producción |

Spring publica correcciones para estos tres avisos en Framework 6.2.20 con soporte comercial y 7.0.9 en la línea mayor. Evaluar una distribución 3.5 mantenida con todos los parches vigentes o una migración independiente a Boot 4, Security 7 y dependencias compatibles. No mezclar Framework 7 con Boot 3.5.

Los dos avisos de Jasper requieren como mínimo 7.0.7 para cubrir ambos según OSV. Elegir un parche mantenido en el momento de la conversión. [Los cambios de formato en Jasper 7](https://github.com/Jaspersoft/jasperreports/blob/master/changes.txt) requieren convertir plantillas y comparar resultados. Las restricciones de entrada reducen exposición, pero no sustituyen el parche.

## Repetición

Desde el backend, generar el listado con `mvnw.cmd dependency:tree "-DoutputFile=target/deps.txt"`. Para cada artefacto utilizar el ecosistema Maven, groupId:artifactId y versión resuelta en [OSV](https://osv.dev/). Comparar los identificadores de aviso con el árbol desplegable y repetir tras cada actualización. En la interfaz usar `npm ci --ignore-scripts` y `npm audit` con el lockfile versionado.
