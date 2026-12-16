# Rendimiento y dependencias del dashboard

## Diseño de consultas

DashboardRepository usa SQL agregado con parámetros enlazados y expresiones SQL internas. El cliente no aporta fragmentos SQL. Las consultas de dimensiones y series sólo devuelven conteos agrupados. Para contar planes se agrupan primero las cuotas por fk_convenio. Los totales de infracciones se calculan sin unir convenios ni cuotas. El detalle solicita una página de hasta 20 claves. No se materializan entidades JPA en el módulo ni se hacen consultas por cada fila.

La ruta principal usa diez consultas de estadísticas en histórico y catorce con período comparable, más la comprobación de sesión. El número es independiente del total de expedientes. Opciones requiere una consulta de tipos y el detalle una consulta por página. Excel utiliza el mismo servicio. Las expresiones sobre texto libre y la agregación de cuotas tienen coste de exploración. No se incorporó caché en el servidor para evitar datos obsoletos o mezclar permisos.

## Índices

El script sql/V007__dashboard_dates.sql es aditivo y manual. Se ensayó en el MySQL temporal con el DDL depurado. No está habilitado para ejecutarse automáticamente. Comprobar SHOW INDEX, espacio, carga, versión, compatibilidad con INPLACE y permisos antes de cualquier ventana autorizada. Una operación LOCK=NONE todavía puede requerir bloqueos de metadatos. No se agregaron índices a campos de texto, estado o importes.

Evidencia de EXPLAIN ANALYZE de etapa 6 con 15.801 filas sintéticas. Para junio de 2024 el acceso por rango redujo lecturas de 15.801 a 88 en fecha y de 15.801 a 26 en fecha_resolucion. El índice compuesto de estado y fecha de cuota todavía leía 628 de 820 y se descartó. Los resultados corresponden a consultas de conteo aisladas, no a toda la carga del nuevo módulo. El histórico completo puede seguir leyendo la tabla. Los filtros temporales usan comparaciones directas y sólo después se agrupa por mes.

## Mediciones locales de etapa 7

Una ejecución de MockMvc con MySQL Community 8.4.5 en loopback, estructura de etapa 6 y V005 y V007. El ensayo de volumen usó identidad de prueba de Spring Security. Se midió hasta obtener los bytes de respuesta en la JVM. No incluye navegador, proxy, proveedor externo ni latencia de red de producción.

| Petición | Tiempo observado |
|---|---:|
| Histórico completo | 273 ms |
| Desde 01/01/2013 hasta 16/12/2026 con comparación | 404 ms |
| Catálogos de filtros | 74 ms |
| Libro Excel del intervalo | 424 ms |

Datos generados por src/test/resources/dashboard-volume.sql dentro de transacción de prueba. El histórico sintético produjo 15.801 infracciones, 191 convenios, 829 cuotas declaradas y 820 registradas. Se verificaron 165 marcas, 24 sin recibo positivo y dos recibos sin marca. Se agregó otro plan a una misma infracción para probar que el total de expedientes permaneciera constante. No son cifras para gestión real. Son observaciones puntuales, sin percentiles ni garantía de concurrencia.

Para reproducir, usar JAVA_HOME de Java 21 y una distribución oficial de MySQL 8.4.5 extraída fuera de target si se va a limpiar el proyecto. Desde el backend ejecutar `python scripts/test_mysql84.py RUTA_MYSQL` y `python scripts/check_jar.py`. El script crea su propio directorio efímero. Sin él las integraciones se omiten. Para repetir el contraste de DDL sustituir sólo en una copia temporal src/test/resources/mysql84-fixture.sql por el esquema sin datos de etapa 6. No importar el respaldo. En el frontend con Node 24 ejecutar `npm run lint -- --max-warnings=0` y `npm run test:security`.

## Auditoría de dependencias del 16/12/2026

Se revisó el árbol resuelto de Maven sin cambios de pom respecto a etapa 5. Se consultó OSV querybatch para 156 coordenadas Maven y spring-boot-jarmode-tools del empaquetado, 157 en total. No se recibieron avisos. Las 116 bibliotecas anidadas en BOOT-INF/lib están incluidas en la consulta. Se incluyeron Spring Security OAuth2 Client y JOSE 7.2.0, oauth2-oidc-sdk 11.38.2 y nimbus-jose-jwt 10.9.1. El control de artefacto no detectó clases JWT propias ni material privado.

npm audit y npm audit --omit=dev devolvieron cero avisos. No se modificaron el lockfile ni las dependencias de ejecución. El proyecto ya usaba Mantine, Tabler y React Query. No había un motor específico de gráficos instalado. Se usaron SVG, CSS y controles existentes. La exportación se limita a texto y números con ZIP y XML del JDK. Playwright Core se usó sólo como herramienta temporal de verificación.

El módulo se carga a demanda. Su JavaScript compilado pesa 24,11 kB y 8,72 kB comprimido. Vite todavía advierte sobre el paquete principal de 736,34 kB. Se mantienen las advertencias de instrumentación de Mockito y de API Java obsoleta. Los escaneos cubren coordenadas publicadas y el lockfile a la fecha. No abarcan el sistema operativo, servidores ni vulnerabilidades desconocidas. Repetir antes de liberar.
