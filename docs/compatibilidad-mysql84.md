# Compatibilidad con MySQL 8.4.5

**Resultado de laboratorio** · El backend se probó contra MySQL Community Server 8.4.5 real en Windows, con Connector/J 26.10.0, Hibernate ORM 6.6.59.Final y HikariCP 6.3.3. La base se creó a partir de los mapeos nuevos. Esto valida la ejecución con el motor solicitado, pero no demuestra equivalencia con el DDL, los datos históricos ni los parámetros de RDS.

## Aislamiento y reproducción

Se utilizó la distribución portátil de Oracle. Se comprobó la firma del ZIP con la clave histórica de MySQL, actualmente expirada, y la firma Authenticode válida del ejecutable. No se instaló servicio ni se utilizó el servidor preexistente del equipo. El ejecutor scripts/test_mysql84.py requiere una distribución extraída y verifica la versión. Desde juzgado2back con Java 21 y Python 3.11 en Windows se puede ejecutar

```powershell
python scripts/test_mysql84.py "C:\ruta\mysql-8.4.5-winx64" --maven "C:\ruta\apache-maven-3.9.14\bin\mvn.cmd"
python scripts/check_jar.py
```

El ejecutor usa --no-defaults, un directorio temporal nuevo, puerto libre en 127.0.0.1, sin MySQL X, credenciales aleatorias y una base exclusiva juzgado_test. Configura las cuentas al iniciar, usa TLS requerido para JDBC local y retira el archivo de inicialización. El permiso SHUTDOWN de la cuenta temporal corresponde exclusivamente a esa instancia para finalizar el proceso. No reproducir esas concesiones en un entorno persistente. No reutilizar el ejecutor con otros directorios de datos ni servidores. Al terminar se cierra MySQL y se elimina su directorio temporal.

Mysql84Test solo se activa mediante las variables de ensayo del ejecutor. Con Maven solo, las pruebas de integración se omiten. El perfil del ensayo crea únicamente tablas nuevas en la base efímera mediante create-only y detiene el arranque ante errores DDL. La aplicación mantiene ddl-auto=none y spring.sql.init.mode=never. No se generaron ni aplicaron migraciones a otras bases.

## Comprobaciones

| Área | Resultado observado |
|---|---|
| Motor, hora y conexión | VERSION() = 8.4.5, sesión UTC, JDBC con TLS requerido. El dialecto se detecta desde JDBC sin MySQL5InnoDBDialect |
| Identidad | Infracciones, entregas, convenios, cuotas, usuarios y roles generan identificadores. RoleRepository usa Integer, coherente con su entidad |
| Relaciones | Se verificaron las dos FK de convenio y pagos_cuotas en information_schema, el puente de entregas y lectura posterior mediante EntityGraph |
| Búsqueda | SQL nativo de última fila por id y los siete filtros paginados por nombre, DNI, acta, dominio, causa, nombre y DNI del titular. No se cambió la numeración de causas |
| JSON y fechas | Se validaron currentPage, totalItems e infracciones, día bisiesto, fecha de resolución, importe textual, valor unitario numérico, cuotas y valor_cuota. Se conserva Date con TemporalType.DATE |
| Persistencia | Alta de un convenio con dos cuotas, modificación de estado y número de recibo por PUT general, nueva lectura y comparación de todo el convenio. Se confirmó el folio por SQL y se ensayó rollback |
| Roles | BCrypt y JWT con usuario de prueba. La revocación de MODERATOR en la base de ensayo se reflejó al reutilizar el token |
| Informes | Convenios con sesión JDBC y consultas sobre el catálogo seleccionado. Ver [validación de Jasper](validacion-jasperreports.md) |

## Requisitos antes de migrar datos

1. Comparar SHOW CREATE TABLE, SHOW INDEX, claves externas y unicidades con los mapeos. Validar AUTO_INCREMENT en todas las PK de negocio, IDs máximos, huérfanos, nombres físicos y mayúsculas con la configuración del destino Linux. Verificar especialmente FK_INFRACCIONES y FK_CONVENIO y la unicidad de convenio por infracción. No imponer índices únicos con duplicados históricos.
2. Se eliminó un tabulador final del mapeo titular_codigo_postal. Confirmar el nombre físico exacto antes de decidir si hace falta renombrar una columna. Roles se mantiene como enum Java textual con JDBC VARCHAR. Si el origen usa otro tipo, revisar los valores y la colación antes de cambiarlo.
3. Tutorial permanece bloqueado y usa GenerationType.AUTO. Hibernate 6 creó tutorials_seq en el ensayo. Si se decide conservar y reactivar el ejemplo, preparar SQL explícito que inicialice la secuencia a partir de la PK existente o migrar su estrategia de forma revisada. No afecta las PK de negocio IDENTITY.
4. Verificar DATE frente a DATETIME o TIMESTAMP, fechas cero, caracteres acentuados, precisión de Float, importes de texto y SQL estricto sobre copia anonimizada. No convertir a DECIMAL ni reinterpretar fecha_pago sin conciliación y aprobación. La prueba no confirma semántica de caja.
5. Mantener UTC en JDBC y serialización. Verificar días civiles en clientes de Argentina. Para RDS exigir verificación de identidad TLS y CA, comparar parámetros, privilegios, latencia y carga. El tamaño de tres conexiones del ensayo no es una recomendación de capacidad real.

**Decisión de migración** · No hay evidencia suficiente para aplicar ALTER a producción. Preparar cambios SQL versionados solo después de revisar un dump y de probar restauración, integridad y reversión con datos autorizados.
