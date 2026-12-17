# Alta de infracciones y número de causa

`POST /api/infraciones` conserva la ruta, el permiso ADMIN, CSRF y la respuesta 201 con la entidad creada. Se genera la causa en el servidor y se ignoran el ID y la causa recibidos. La edición manual en PUT no cambió. No hay migración SQL.

## Regla aplicada y validación administrativa pendiente

La versión anterior sumaba uno al texto de la última fila por ID. Fallaba si no había filas, faltaba el valor o no cabía en un entero de Java. También podía generar un número ya ocupado cuando la última fila tenía una causa menor.

Para este cambio se adoptó una serie global basada en las filas existentes. Antes de promover a una base histórica, confirmar con el Juzgado si hay series independientes, reinicios o un primer número reservado.

* Base vacía o sin números positivos válidos → 1.
* Se omiten nulos, cadenas vacías, signos, decimales, sufijos y formatos como 12/2025. Sólo se consideran dígitos ASCII después de quitar espacios exteriores. Para comparar, se descartan ceros iniciales.
* Con 9, 00100, 99, 99 y una última causa alfanumérica, el alta recibe 101. Se conservan los valores anteriores sin modificar ni deduplicar.
* La comparación usa longitud y orden de los dígitos normalizados. La suma usa BigInteger. Si el resultado supera VARCHAR(255), se aborta con HTTP 409. No se reinicia la serie.

## Concurrencia y límites

El servicio serializa las altas en la misma instancia hasta terminar la transacción. Entre instancias conectadas al mismo escritor InnoDB, se bloquea la primera fila por clave primaria con SELECT FOR UPDATE antes de leer el máximo. El aislamiento REPEATABLE READ permite bloquear también el rango vacío. La transacción incluye lectura del número, asignación, inserción y confirmación. El bloqueo se libera al confirmar o revertir.

En un primer alta desde varios procesos con la tabla vacía, los bloqueos de intervalo pueden coexistir y producir un interbloqueo al insertar. Una víctima de bloqueo traducida por Spring a PessimisticLockingFailureException recibe 409. Verificar el estado antes de volver a intentar. No se reintentan automáticamente solicitudes HTTP.

Esta coordinación cubre altas que siguen el mismo protocolo. No impide duplicados por PUT, importaciones ni escrituras directas. Tampoco evita reutilizar un máximo eliminado o corregido. No se agregó UNIQUE sobre causa por las repeticiones históricas. Si se exige no reutilización, acordar el alcance y el valor inicial de un contador persistente con el Juzgado antes de migrar. La búsqueda del máximo recorre los textos de la tabla en cada alta. Medir la latencia con el volumen previsto.

## Diagnóstico y pruebas

El controlador registra `alta_infraccion_fallida` con los tipos de excepción y el código del motor, sin incluir el cuerpo, el mensaje SQL ni datos personales en ese evento. Los errores de persistencia revierten la operación y devuelven un error sin detalles internos. Se eliminó la captura indiscriminada de Exception. La falta de espacio en la columna registra `alta_infraccion_denegada motivo=numeracion_agotada`.

Reproducir sólo en el [laboratorio sintético](etapa8-dockerizacion.md) desde una instancia MySQL nueva. Las pruebas iniciales de Mysql84Test requieren la tabla vacía. Cubren primera alta, identificadores enviados por el cliente, textos inválidos, duplicados, números fuera de orden, límite de columna, rollback por longitud de acta, ocho solicitudes concurrentes a una base vacía y cinco pares de altas desde dos servicios independientes con una causa inicial. No se usaron bases de AWS.
