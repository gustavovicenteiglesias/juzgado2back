# Migración controlada a MySQL 8.4.5

Procedimiento futuro para el DBA. Ningún contenedor de destino importa datos ni ejecuta DDL. Spring usa `ddl-auto=none` y `spring.sql.init.mode=never`. El laboratorio usa datos generados, V005 y V007 en esquemas efímeros.

## Antes de importar

1. Acordar ventana, punto de corte de escritura, tolerancia de pérdida y plazo de recuperación. Conservar el origen inalterado. Cifrar copia y manifiesto SHA-256 fuera del repositorio y de los contextos de Docker. Validar recuperación en un destino restringido antes de seguir.
2. Comparar DDL, motor, collation, tipos, zona horaria, claves, AUTO_INCREMENT, índices, triggers y definidores contra destino vacío. Rechazar instrucciones de administración, cambios globales, eliminación de bases y definidores heredados del dump. No importar usuarios del servidor. Revisar por separado las cuentas locales de aplicación. No exportar hashes a informes.
3. Obtener línea base por tabla, claves distintas, máximos, nulos, relaciones huérfanas, duplicados de correo normalizado, fechas anómalas y sumas de control por lote ordenado por clave. Comparar importes originales sin recalcular deudas. Ejecutar consultas de control sin devolver identidades.

```sql
SELECT VERSION(), @@session.sql_mode, @@session.time_zone, @@log_bin,
       @@log_bin_trust_function_creators;
SELECT COUNT(*) AS grupos_duplicados FROM (
  SELECT LOWER(TRIM(email)) FROM users WHERE email IS NOT NULL
  GROUP BY LOWER(TRIM(email)) HAVING COUNT(*) > 1
) d;
SELECT COUNT(*) AS sin_correo FROM users WHERE email IS NULL OR TRIM(email)='';
SELECT COUNT(*) AS convenios_huerfanos FROM convenio c
LEFT JOIN infracciones i ON c.fk_infracciones=i.id WHERE i.id IS NULL;
SELECT COUNT(*) AS cuotas_huerfanas FROM pagos_cuotas p
LEFT JOIN convenio c ON p.fk_convenio=c.id WHERE c.id IS NULL;
SHOW INDEX FROM infracciones;
SHOW TRIGGERS;
```

## Fechas

La etapa 6 registró 29 fechas cero y 8 años menores a 1000 en infracción, 6 años menores a 1000 en resolución, 43 filas distintas y 16 pares invertidos. Recontar en cada lote. Importar primero en una zona restringida con fechas como texto y preservar el literal, clave, campo, lote, motivo y checksum. Diferenciar ausencia, cero, año fuera de rango, calendario inválido e inversión. Nunca normalizar sobre el único original ni desactivar el modo estricto global. Bloquear el pase hasta acordar con el Juzgado la proyección nullable para fechas inválidas y la trazabilidad de correcciones. Mantener las inversiones válidas de calendario para revisión. No inventar fechas de cobro. Verificar ida y vuelta de DATE, TIMESTAMP y UTC en el día local.

## Permisos y orden

* DBA de migración separado, con DDL acotado al esquema. Crear los triggers con una cuenta definidora estable y restringida. V005 usa el ejecutor como definidor por omisión. Conservar TRIGGER sobre users y user_roles, SELECT de los campos OLD/NEW e INSERT sobre access_events para ese definidor. Retirar DDL sobrante sin borrar la cuenta. Revisar privilegios efectivos con SHOW GRANTS.
* Si el binlog impide crear triggers con error 1419, [AWS documenta el parámetro de confianza](https://repost.aws/knowledge-center/rds-mysql-functions). Solicitar autorización para habilitar temporalmente log_bin_trust_function_creators en un grupo propio. Revisar alcance compartido, aplicación y posibles reinicios. Restringir creadores, restaurar el valor previo y verificar la ejecución con la cuenta normal. No solicitar SUPER. El laboratorio sin binlog no reproduce esa política.
* Usuario de aplicación limitado al origen privado y REQUIRE SSL. SELECT en tablas operativas y catálogos, DML estrictamente por operación en infracciones, convenios, cuotas y tabla puente. Para OIDC, SELECT de id, username, email, oidc_enabled, oidc_issuer y oidc_sub en users, UPDATE sólo de oidc_issuer y oidc_sub, SELECT en roles y user_roles y de id y account_id en access_events. Sin escritura directa de eventos, gestión de permisos, DDL ni TRIGGER. Ensayar permisos positivos y negativos en la copia antes de aceptar la matriz.
* Importar a un esquema nuevo tras aprobar las excepciones. Confirmar ausencia de objetos parciales. Resolver duplicados antes de V005. Aplicar una sola vez en orden con cliente MySQL 8.4 y login path de migración protegido. Usar una CA PEM verificada. No usar --force.

```bash
set -e
mysql --login-path=migracion --host="$RDS_ENDPOINT" --ssl-mode=VERIFY_IDENTITY --ssl-ca="$CA_PEM" "$DB_NAME" < sql/V005__google_identity.sql
# Revisar los cinco triggers, permisos y la inexistencia de índices equivalentes.
mysql --login-path=migracion --host="$RDS_ENDPOINT" --ssl-mode=VERIFY_IDENTITY --ssl-ca="$CA_PEM" "$DB_NAME" < sql/V007__dashboard_dates.sql
```

V005 deja deshabilitadas las cuentas hasta aprobación local. Verificar identidad única, par issuer/sub, cinco triggers y registro de eventos con cuentas sintéticas en ensayo. Para cuentas externas sin Gmail ni Workspace exigir vinculación administrativa previa. V007 añade ix_infracciones_fecha e ix_infracciones_resolucion. Medir espacio, espera de metadata locks, EXPLAIN y latencia antes y después. Detener si INPLACE o LOCK=NONE no son posibles. No degradar a copia bloqueante. El DDL puede confirmar parcialmente. Registrar versión, checksum y paso alcanzado fuera del repositorio.

## Aceptación

Repetir controles iniciales, comprobar claves y secuencias, totales y checksums por lote, cuarentena íntegra, fechas e importes, índices y triggers activos. Validar con SHOW SESSION STATUS LIKE 'Ssl_cipher' desde la conexión de ensayo. Probar lectura, escritura autorizada y denegaciones con datos sintéticos, dashboard, XLSX y PDF. No habilitar tráfico ante diferencias sin justificar. Consultar [rollback](rollback.md).
