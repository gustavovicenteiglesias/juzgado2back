# Administración de usuarios autorizados

## Preparación en MySQL 8.4.5

1. Trabajar sobre una copia aislada y respaldada. Revisar SHOW CREATE TABLE de users, roles y user_roles, índices, triggers, colaciones y restricciones. Revisar correos vacíos, repetidos después de LOWER(TRIM(email)), con espacios o sin propietario verificable. Confirmar nombres únicos de roles y ausencia de asociaciones huérfanas. Detenerse ante inconsistencias. La entidad histórica limita username a 20 caracteres y email a 50.
2. Aplicar una sola vez [V005](../sql/V005__google_identity.sql) con una cuenta de migración controlada. ALTER y CREATE realizan confirmaciones implícitas. Verificar primero en ensayo y prever ventana de mantenimiento. No repetir a ciegas un script parcialmente aplicado. Comprobar que el definidor de los triggers exista y conserve permisos mínimos sobre las tablas y el registro de auditoría. El script no forma parte del arranque de Hibernate.
3. Todas las cuentas quedan deshabilitadas para OIDC inicialmente. Se conservan usuarios, roles y hashes. Verificar las cinco definiciones de triggers, la unicidad del correo normalizado y del par de identidad. Para detener el acceso, deshabilitar la cuenta en vez de borrar datos o restaurar el login por contraseña.

## Primer administrador y altas posteriores

Requerir autorización institucional documentada, verificación de identidad por canal independiente y revisión por otra persona. Usar cuentas SQL individuales con auditoría. El rol ADMIN de la aplicación no concede privilegios SQL. Verificar los roles históricos antes de habilitar cualquier cuenta. No hay alta desde la interfaz ni desde Google.

Ejemplo parametrizado para una cuenta existente. Ejecutar paso a paso con parámetros enlazados en una transacción. Confirmar exactamente una cuenta y un rol ROLE_ADMIN. Si el vínculo ya existe, omitir el INSERT. Revisar la lista completa de roles y comprobar los resultados antes de COMMIT. Ante cualquier discrepancia ejecutar ROLLBACK.

```sql
START TRANSACTION;
SELECT id, username, email, oidc_enabled, oidc_sub IS NOT NULL AS linked
FROM users WHERE id = ? AND email = ? FOR UPDATE;
SELECT id, name FROM roles WHERE name = 'ROLE_ADMIN' FOR UPDATE;
SELECT r.id, r.name FROM user_roles ur JOIN roles r ON r.id = ur.role_id
WHERE ur.user_id = ? FOR UPDATE;
INSERT INTO user_roles(user_id, role_id) VALUES (?, ?);
UPDATE users SET oidc_enabled = 1 WHERE id = ? AND oidc_enabled = 0;
-- Revisar los cambios. Confirmar sólo tras la revisión.
```

Si faltan el rol o la cuenta, un administrador de base debe provisionarlos explícitamente. Crear sólo un rol de la enumeración aprobada si está ausente. Para un usuario nuevo usar INSERT INTO users(username,email,password,oidc_enabled) VALUES (?,?,'!',0) tras verificar compatibilidad con las restricciones reales. El marcador no es un hash utilizable. Nunca cambiar el hash de una cuenta histórica. Repetir la revisión y asignar el menor rol necesario. Evitar cuentas compartidas y conservar una segunda vía administrativa controlada.

## Vinculación y revocación

Todo ingreso exige email_verified verdadero y coincidencia exacta del correo local salvo mayúsculas. No se eliminan puntos ni alias. En Gmail y Workspace con hd firmado, el primer acceso vincula el par issuer y sub bajo bloqueo de fila. El dominio nunca asigna roles. Los demás usuarios requieren vinculación previa, por decisión administrativa ante la [advertencia de Google sobre cuentas externas](https://developers.google.com/identity/gsi/web/guides/verify-google-id-token).

Obtener el sub por un proceso institucional independiente que valide un ID token de Google para el cliente correcto con una biblioteca oficial. Confirmar el sujeto, emisor y el control actual del correo con el titular. No aceptar un sub dictado por el usuario, un JWT decodificado sin verificar ni capturas. Si no existe evidencia suficiente, dejar la cuenta deshabilitada. No conservar tokens en el ticket.

```sql
UPDATE users SET oidc_issuer='https://accounts.google.com', oidc_sub=?
WHERE id=? AND email=? AND oidc_enabled=0 AND oidc_sub IS NULL AND oidc_issuer IS NULL;
```

Exigir una fila afectada, revisión doble y luego habilitar. Un cambio de correo o de titular requiere deshabilitar, investigar y tramitar una nueva autorización. No sobrescribir el vínculo existente. Para suspender usar UPDATE users SET oidc_enabled=0 WHERE id=?. Para revocar un permiso usar DELETE FROM user_roles WHERE user_id=? AND role_id=? dentro de la transacción revisada. Verificar que quede administración disponible. No editar nombres del catálogo de roles. Los cambios de autorización invalidan la sesión en su siguiente solicitud, incluso si se restaura el permiso entre ambas.

Los triggers registran usuario SQL, momento, evento e identificadores internos en access_events. Usar cuentas individuales, restringir su lectura y exportar eventos a almacenamiento protegido según la política municipal. La aplicación necesita SELECT de autorización y auditoría y UPDATE sólo de oidc_issuer y oidc_sub en users para el enlace inicial. Conservar los permisos de negocio por separado. No otorgarle administración de usuarios, roles, eventos, DDL ni modificación de hashes.
