# Retorno a la versión anterior

Mantener por ambiente un registro protegido de versión con los dos SHA, IDs de imagen, compose.yaml, deploy/rds.properties, variables no secretas, referencias a versiones de secretos, CA, checksums SQL y punto de recuperación. Conservar las dos imágenes anteriores localmente y una copia verificada fuera del host.

1. Ante pérdida de acceso, fallas TLS, errores de permisos, informes incompletos, OOM o discrepancias de datos, suspender el tráfico en coordinación con el responsable de Traefik y detener escrituras. Conservar métricas y evidencia sin cookies, códigos ni parámetros personales. Relevar si hubo operaciones desde el corte.
2. Si el esquema es compatible, recuperar en el mismo proyecto la pareja anterior, con la misma red, dominio y secretos válidos. Para una primera instalación sin versión Docker previa, detener sólo los dos servicios nuevos y coordinar el retorno al sistema anterior después de conciliar escrituras. No exponer una versión sin OIDC sobre las rutas nuevas.
3. Desde la carpeta del release anterior, con ruta absoluta a su archivo de variables y el mismo JUZGADO_PROJECT, ejecutar lo siguiente.

```bash
set -e
docker compose --env-file "$ENV_ANTERIOR" -f compose.yaml config -q
docker compose --env-file "$ENV_ANTERIOR" -f compose.yaml up -d --no-build --pull never --wait --wait-timeout 180
docker compose --env-file "$ENV_ANTERIOR" -f compose.yaml ps
```

4. Las sesiones en memoria se pierden al recrear el backend. Verificar TLS, ingreso, permisos, cierre, informes y recuentos antes de rehabilitar tráfico. Confirmar ausencia de routers duplicados. No retirar volúmenes, red proxy ni servicios vecinos.
5. Si el problema es de datos, detener la aplicación nueva. No revertir V005 borrando identidades o eventos ni repetir DDL parcial. Evaluar V007 por separado. Con autorización del DBA restaurar snapshot o PITR en otra instancia aislada, verificar identidad TLS, conciliar escrituras posteriores sin duplicar movimientos y repetir los controles de [migración](migracion-base-datos.md). Cambiar endpoint sólo tras aprobación y conservar la evidencia original. Registrar tiempos y pérdida efectiva. No se ha ensayado una recuperación en RDS.
