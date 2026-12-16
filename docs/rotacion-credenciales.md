# Rotación de credenciales antes de publicar

**Pendiente.** Ninguna credencial de producción fue revocada o cambiada. Los commits nuevos eliminan material del árbol vigente. Los objetos históricos, main y las ramas anteriores lo conservan. No reescribir el historial durante esta etapa. Restringir el acceso a repositorios y copias de respaldo.

| Prioridad | Responsable propuesto | Acción futura y comprobación |
|---|---|---|
| P0 | Infraestructura y DBA | Inventariar consumidores de la cuenta MySQL expuesta. Crear cuenta nueva de mínimo privilegio por ambiente, validar con copia aislada y coordinar el cambio. Retirar acceso anterior solo tras confirmar la transición de todos los clientes |
| P0 | Aplicaciones | Crear clave JWT independiente y aleatoria en gestor de secretos. Sustituir simultáneamente en las instancias durante ventana aprobada. Confirmar que un token de la firma anterior se rechaza y que funciona un nuevo login. Preavisar reautenticación |
| P0 | Responsable TLS | Tratar PKCS#12 y su contraseña como potencialmente comprometidos. Identificar certificado y servicios dependientes de forma segura, determinar si contienen clave privada y si están vigentes. Si corresponde emitir otro par de claves y certificado, verificar cadena y dominios y coordinar revocación del anterior con el responsable |
| P0 | Responsable del Juzgado | Revisar altas y elevaciones históricas, en especial administradores, usuarios compartidos y roles sin justificación. Revisar actividad de cuentas dudosas y aplicar recuperación individual si se confirma exposición |
| P1 | Operaciones | Revisar registro histórico retirado, respaldos, artefactos, logs de CI y copias distribuidas. Si contienen otros secretos, inventariar y rotar también esos valores. Revisar reutilización entre ambientes |

## Secuencia para una ventana autorizada

1. Asignar titular y suplente. Registrar alcance, identificador de versión del secreto y fecha sin incluir el valor. Conservar evidencia y respaldos protegidos.
2. Preparar reemplazos independientes. Probar arranque, permisos, login, rechazos esperados y TLS en ensayo. No volver a incluir secretos en el JAR.
3. Aprobar ventana, notificar corte de sesiones y actualizar consumidores. Verificar accesos y errores sin registrar cabeceras ni credenciales.
4. Retirar material anterior únicamente cuando se confirme continuidad. Ante una falla utilizar una versión de aplicación compatible y material nuevo válido. Evitar restaurar claves expuestas.
5. Verificar rechazo de credenciales anteriores y registrar el cierre con evidencia saneada. Resolver por separado la política de conservación o saneamiento de copias históricas. Ningún cambio de historial reemplaza la rotación.
