# Migración de JasperReports 6.21.5 a 7.1.1

16/12/2026 · Todos los expedientes, movimientos, importes e identificadores de los ejemplos son ficticios. Las plantillas conservan la identificación institucional. Los PDF de esta carpeta son material de prueba sin validez administrativa.

## Conversión

Se convirtieron Cedula, Cedula2026, Convenio, oficio, oficionuevo, PortadaJuzgado2 y recibo al formato JRXML de [JasperReports 7](https://github.com/Jaspersoft/jasperreports/blob/master/changes.txt). Los elementos y propiedades de fuente se trasladaron al formato con kind. Se adaptaron las bandas, consultas, expresiones, parámetros del conjunto de datos y columnas de la tabla de cuotas. Se comprobó contra a434ab1 la igualdad del nombre, UUID, medidas, márgenes, parámetros y clases, textos estáticos y familias de fuentes. Coinciden los UUID, ubicaciones y dimensiones de los 246 elementos de las siete plantillas.

Se mantienen JasperReports base, jasperreports-pdf y jasperreports-jdt en 7.1.1. El árbol resuelve también jasperreports-pdf-core, OpenPDF 1.3.43.jaspersoft.2 y el compilador ECJ. El logo proviene de reports/logo.png. El controlador solo solicita recursos fijos del classpath y cierra los streams de entrada. No existe una operación para subir, elegir por URL o ejecutar una plantilla externa. La prueba de plantillas comprueba referencias locales. No admitir JRXML aportado por usuarios, aunque se conserve este control.

## Comparación visual reproducible

Se generaron dos series con los mismos datos de prueba y la misma base SQL sintética. Para la referencia definitiva se tomó la versión 6 del commit 43d44be, se completó el acto resolutorio sintético y se empleó el esquema fijo de 7a38a35. Se conservó la versión de las plantillas antiguas en Git. Con Jasper 7 se ejecutó el mismo flujo en los nueve endpoints. Todos los ejemplos constan de una página A4 de 595 × 842 puntos.

| Ejemplo | Jasper 6 | Jasper 7 | Píxeles distintos |
|---|---|---|---:|
| portada | [Antes](pdf-sinteticos/antes/portada.pdf) | [Después](pdf-sinteticos/despues/portada.pdf) | 0 |
| cedula | [Antes](pdf-sinteticos/antes/cedula.pdf) | [Después](pdf-sinteticos/despues/cedula.pdf) | 0 |
| cedulatitular | [Antes](pdf-sinteticos/antes/cedulatitular.pdf) | [Después](pdf-sinteticos/despues/cedulatitular.pdf) | 0 |
| oficio | [Antes](pdf-sinteticos/antes/oficio.pdf) | [Después](pdf-sinteticos/despues/oficio.pdf) | 0 |
| convenio | [Antes](pdf-sinteticos/antes/convenio.pdf) | [Después](pdf-sinteticos/despues/convenio.pdf) | 0 |
| recibo | [Antes](pdf-sinteticos/antes/recibo.pdf) | [Después](pdf-sinteticos/despues/recibo.pdf) | 0 |
| recibocuotas | [Antes](pdf-sinteticos/antes/recibocuotas.pdf) | [Después](pdf-sinteticos/despues/recibocuotas.pdf) | 0 |
| recibocuota-individual | [Antes](pdf-sinteticos/antes/recibocuota-individual.pdf) | [Después](pdf-sinteticos/despues/recibocuota-individual.pdf) | 0 |
| reciboanticipo | [Antes](pdf-sinteticos/antes/reciboanticipo.pdf) | [Después](pdf-sinteticos/despues/reciboanticipo.pdf) | 0 |

[Vista conjunta ampliable](pdf-sinteticos/comparacion.png). A la izquierda se presenta la referencia de cada par y a la derecha la versión migrada.

![Pares de documentos sintéticos](pdf-sinteticos/comparacion.png)

Se compararon texto extraído y tamaño de página con PyMuPDF. Se rasterizaron los pares con pdftoppm a 144 ppp en Windows, 1190 × 1684 píxeles, y se compararon todos los canales RGB. No hubo diferencias. Se revisó visualmente la plancha. Poppler avisó de la disponibilidad de la fuente Symbol en el entorno de revisión. La primera comparación con PyMuPDF, independiente del renderizador Poppler, también coincidió. La prueba visual no compara bytes de archivo, fechas de creación ni identificadores internos. Para repetir la comparación, generar las dos series en la misma fecha y zona, pues algunos reportes imprimen el día actual.

## Prueba de fuentes en Linux

Ubuntu 22.04.2 en WSL 2, OpenJDK 21.0.13.1 headless, Fontconfig y clases extraídas del JAR. Se usaron dos configuraciones temporales. Con DejaVu, fc-match eligió DejaVu Sans y ReportFontProbe detectó correctamente que Arial no estaba disponible. Con acceso local temporal a Arial del equipo anfitrión se verificaron Regular, Bold, Italic y Bold Italic, glifos acentuados y exportación de las siete plantillas.

El diagnóstico está en src/test/java/com/bezkoder/spring/data/jpa/pagingsorting/ReportFontProbe.java. Para repetirlo en Linux desde la raíz del proyecto con Java 21 y Maven instalados, usar un directorio de extracción nuevo.

```bash
sh mvnw package -DskipTests
probe_dir=$(mktemp -d)
jarfile=$(realpath target/spring-boot-jpa-paging-sorting-0.0.1-SNAPSHOT.jar)
(cd "$probe_dir" && jar xf "$jarfile" BOOT-INF/classes BOOT-INF/lib)
fc-match Arial
java -Djava.awt.headless=true -cp "target/test-classes:$probe_dir/BOOT-INF/classes:$probe_dir/BOOT-INF/lib/*" com.bezkoder.spring.data.jpa.pagingsorting.ReportFontProbe
```

El diagnóstico Linux evalúa fuentes y exportación con un origen vacío, sin conectarse a MySQL. Es esperable el aviso de conexión ausente de la tabla del convenio en esa prueba. La validación completa de cuotas y JDBC se realizó en Windows con MySQL 8.4.5. No se distribuyen fuentes de Windows. Antes de desplegar, suministrar Arial con licencia adecuada o aprobar una sustitución y repetir la comparación en el entorno de destino. Ver [validación funcional](validacion-jasperreports.md).
