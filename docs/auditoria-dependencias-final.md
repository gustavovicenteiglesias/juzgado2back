# Auditoría de dependencias de la etapa 4

Fecha del análisis 16/12/2026. Spring Boot 4.2.0 dentro del período comunitario de [Spring](https://spring.io/support-policy/). El [anuncio oficial](https://spring.io/blog/2026/11/19/spring-boot-4-2-0-available-now/) y el [BOM en Central](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/4.2.0/) se contrastaron con la resolución efectiva. [JasperReports 7.1.1](https://github.com/Jaspersoft/jasperreports/releases) se verificó en [Central](https://repo.maven.apache.org/maven2/net/sf/jasperreports/jasperreports/7.1.1/).

**Resultado** · Cero avisos devueltos por OSV para las coordenadas finales consultadas y cero por npm audit. Los cinco avisos previos se reprodujeron al consultar las versiones anteriores. No queda ningún aviso crítico o alto detectado en este alcance para el que corresponda aceptar riesgo o proponer una excepción.

## Comprobación de los cinco avisos

| Aviso | Biblioteca anterior | Uso relevante | Versión final y estado |
|---|---|---|---|
| [CVE-2026-59281](https://spring.io/security/cve-2026-59281/) · GHSA-549f-4rpc-3rw9 | spring-web 6.2.19 | EscapedErrors, sin vistas de ese tipo identificadas | 7.1.0, fuera del rango avisado |
| [CVE-2026-47890](https://spring.io/security/cve-2026-47890/) · GHSA-j9f9-w8pj-32f8 | spring-webmvc 6.2.19 | Fragmentos SSE, sin uso identificado | 7.1.0, fuera del rango avisado |
| [CVE-2026-47884](https://spring.io/security/cve-2026-47884/) · GHSA-pc63-qcmh-9cmg | spring-webmvc 6.2.19 | XsltView, sin uso identificado | 7.1.0, fuera del rango avisado |
| [CVE-2025-10492](https://github.com/advisories/GHSA-7c3f-cg9x-f3gr) | JasperReports 6.21.5 | Deserialización de datos no confiables | 7.1.1, posterior a 7.0.4 y sin aviso |
| [CVE-2026-6009](https://github.com/advisories/GHSA-9wxq-mwqw-8hhg) | JasperReports 6.21.5 | Deserialización de datos no confiables | 7.1.1, posterior a 7.0.7 y sin aviso |

La evaluación de alcance funcional es adicional a la corrección por versión. Se mantienen exclusivamente JRXML propios, nombres fijos y logo local. El paquete no debe incluir archivos .jasper antiguos ni admitir rutas externas en la API.

## Método y cobertura

1. Generar el árbol final con `mvnw.cmd dependency:tree "-DoutputFile=target/deps4.txt"`. Se consultaron las 149 dependencias resueltas, 16 directas y 133 transitivas. Por alcance, 102 de compilación, 13 de ejecución, 33 de prueba y 1 provista. Se excluyó la coordenada de la propia aplicación.
2. Consultar el servicio [OSV querybatch](https://google.github.io/osv.dev/post-v1-querybatch/) con ecosystem Maven, nombre groupId:artifactId y versión por artefacto. Se comprobó la cantidad de resultados. La consulta de control sobre el árbol de la etapa anterior reprodujo los cinco identificadores de la tabla.
3. Se contrastaron las bibliotecas de BOOT-INF/lib con el árbol. El JAR inspeccionado contenía 107 bibliotecas. Se añadió a OSV spring-boot-jarmode-tools 4.2.0 que introduce el empaquetador, para un total de 150 consultas finales. No se enviaron fuentes ni datos judiciales al registro. Se verificó el JAR con scripts/check_jar.py.
4. Se ejecutaron npm audit y npm audit --omit=dev sobre el lockfile del frontend 9604c8d. No hubo avisos de ningún nivel. No se cambiaron dependencias del navegador ni se usó --force.

## Límites y seguimiento

El resultado refleja la cobertura y el estado de las bases de avisos a la fecha indicada. No prueba ausencia de fallos desconocidos ni cubre el sistema operativo, fuentes, JDK, MySQL Server, complementos de construcción o configuración de infraestructura. Para variantes de proveedor como OpenPDF 1.3.43.jaspersoft.2 se consultó la coordenada exacta. No se presume que OSV detecte todos los fallos de proyectos derivados.

Antes de publicar, repetir el análisis sobre el artefacto exacto, inventariar la imagen y revisar los avisos del proveedor. Bloquear si hay un componente sin soporte vigente o alertas críticas o altas sin tratamiento verificado. Si aparece una alerta, documentar versión, criticidad, ruta de exposición, responsable y parche. No se acepta automáticamente el riesgo por tratarse de una dependencia transitiva.
