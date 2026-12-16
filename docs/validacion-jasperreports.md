# Validación de JasperReports en Java 21

Etapa 4 · JasperReports 7.1.1, jasperreports-pdf y jasperreports-jdt. Se verificó la conversión de las siete fuentes JRXML, los nueve endpoints y el cierre JDBC. Las plantillas compiladas antiguas no forman parte del JAR. Ver [PDF antes y después](migracion-jasperreports7.md).

## Cobertura de documentos

| Endpoint GET bajo /api | Fuente JRXML | Prueba |
|---|---|---|
| /portada/{id} | PortadaJuzgado2 | PDF con escudo |
| /cedula/{id} | Cedula2026 | PDF del infractor |
| /cedulatitular/{id} | Cedula2026 | PDF del titular |
| /oficio/{id} | oficionuevo | PDF con datos del expediente |
| /convenio/{id} | Convenio | Cuatro PDF sucesivos con dos cuotas, pool máximo de tres conexiones |
| /recibo/{id} | recibo | PDF de importe textual convertido por la lógica existente |
| /recibocuotas/{id} | recibo | PDF de cuota por infracción |
| /recibocuotas/{id}/{cuotaId} | recibo | PDF de cuota individual y rechazo por pertenencia incorrecta |
| /reciboanticipo/{id} | recibo | PDF del anticipo |

JasperTemplatesTest compila además Cedula y oficio, versiones anteriores sin endpoint activo. No se certifica su contenido impreso. Mysql84Test genera doce respuestas PDF con rol MODERATOR y datos sintéticos locales. Se verifica estado 200, tipo de contenido, firma PDF, fin del archivo, apertura con PdfReader, existencia de páginas, texto extraíble, fuentes en la primera página y recursos gráficos en los documentos con escudo.

## Recursos y diseño

- Se sustituyeron las seis referencias al servidor municipal por reports/logo.png, copia exacta del escudo municipal de juzgadoFront2026/public/logo192.png. No se consultó el sitio real. No se modificaron coordenadas, dimensiones, estilos, textos, tipografías ni fórmulas. No se puede asegurar que el archivo remoto histórico sea idéntico.
- Las plantillas usan Arial y SansSerif. El ensayo de integración pasó en Windows con Java 21. En Ubuntu la sonda detectó ausencia de Arial y pasó al habilitar temporalmente las cuatro variantes del anfitrión. No se redistribuyeron fuentes. Confirmar provisión y licencia de Arial en la instalación Linux de destino. Comprobar acentos, moneda, cortes de página, campos largos y posición de firma mediante comparación visual con muestras autorizadas. Las pruebas estructurales no sustituyen esa revisión.
- El JAR incluye RECIBODEPAGO.png. El JRXML activo de recibo no contiene una expresión de imagen que lo utilice. No se incorporó como fondo nuevo.
- Los parámetros de recibos y las reglas de fechas, anticipos e importes se preservaron. La emisión de un PDF no certifica un movimiento de Caja.

## Acceso a datos y liberación

PdfController abre cada plantilla en try-with-resources. Solo el convenio requiere una conexión JDBC adicional. Se cierra al terminar el llenado, antes de exportar la respuesta. Las otras plantillas activas reciben parámetros y JREmptyDataSource. Las respuestas que antes usaban Optional.get se resuelven con 404 ante causa ausente. También se verifica la presencia de convenio cuando corresponde.

Convenio.jrxml consultaba todas las cuotas del esquema fijo juzgado2 para el conjunto principal, aunque imprimía únicamente el primer detalle. Ahora usa el catálogo de la conexión, filtra por id_convenio y limita el conjunto principal a una fila. La tabla interna conserva el filtro parametrizado por convenio y recupera sus cuotas. Verificar por separado convenios históricos sin cuotas, ya que la consulta principal no produce filas si falta el cronograma.

La suite mide las conexiones activas de Hikari después de cada petición y exige cero. La prueba de error simula una excepción al preparar la sentencia y exige que se cierre la conexión. La comparación de los nueve pares a 144 ppp dio cero píxeles diferentes en el mismo entorno. No se hicieron pruebas de carga concurrente, validación jurídica de comprobantes ni ensayos de impresión física.

## Riesgo antes del corte

Los dos avisos de deserialización de Jasper 6 dejaron de aparecer en la [auditoría final](auditoria-dependencias-final.md). Permanecen como condiciones de publicación la disponibilidad de fuentes con licencia y la validación visual con datos de ensayo representativos del uso real. La prueba de fuentes en Linux usa un origen de datos vacío. Para la tabla de cuotas y la comprobación del pool se utiliza la [suite con MySQL](compatibilidad-mysql84.md).
