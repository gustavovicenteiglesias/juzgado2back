# Etapa 7 · Panel de gestión operativa

16/12/2026. Backend de partida 367a502, frontend 73e2a9d, ramas feature/aws-deployment. Alcance definido a partir de los seis informes locales de etapa 6. Los archivos históricos y el respaldo permanecen fuera de los commits.

## Uso

1. Entrar con una cuenta ADMIN o MODERATOR y elegir **Gestión** en la barra superior. La ruta es /dashboard y el ingreso habitual sigue abriendo Infracciones.
2. Se muestra el histórico completo, incluso los registros anteriores a 2013. Para comparar elegir año, mes o ambas fechas, seleccionar las categorías y pulsar Aplicar. El año y el mes completan fechas. Los cambios sin aplicar no alteran la descarga. El resumen indica los filtros activos.
3. En General seleccionar una barra anual para ver los meses. El selector de granularidad sólo cambia el gráfico. Usar Ver expedientes en la tarjeta de infracciones para abrir una lista paginada con la cohorte aplicada y navegar a las fichas originales.
4. En Gestión judicial revisar el texto clasificado provisionalmente. En Convenios y cuotas verificar cantidades y marcas. En Calidad distinguir datos ausentes de incoherencias. Volver a Todo el histórico para estudiar infracciones que no tienen una fecha válida.
5. Exportar Excel genera una hoja de agregados para todos los módulos con la selección aplicada. No se exportan expedientes ni datos de personas.

No se creó el modelo financiero ni se calcularon ingresos o deuda. Se conservan los textos y las operaciones históricas. La fecha de una cuota se presenta como programación. El catálogo inicial de organismos y las equivalencias de actos y tipos requieren revisión del Juzgado. El uso de códigos restringidos impide mostrar texto libre, con la contrapartida de agrupar variantes no admitidas.

## Capturas de ensayo

Chrome local, interfaz compilada y respuestas de MySQL sintético reproducidas mediante interceptación de solicitudes. Perfil de prueba MODERATOR y navegación de detalle simulada. No se conectó el navegador a Google ni a servidores reales. Los volúmenes y series son exclusivamente ilustrativos.

| Vista | Captura |
|---|---|
| General | [Histórico completo](capturas-etapa7/general.png) |
| Comparación | [Dos intervalos desplazados un año](capturas-etapa7/comparacion.png) |
| Gestión judicial | [Actos y tipos](capturas-etapa7/judicial.png) |
| Convenios y cuotas | [Planes, marcas y programación](capturas-etapa7/convenios.png) |
| Calidad de datos | [Cobertura y anomalías](capturas-etapa7/calidad.png) |
| Móvil | [Vista de 390 píxeles](capturas-etapa7/movil.png) |

## Implementación y validación

Se incorporó un módulo Java separado con controlador, servicio de lectura, repositorio JDBC, DTOs, reglas y exportación. La primera revisión de etapa 6 demostró que Tutorial exigía una secuencia inexistente. Sus rutas permanecían denegadas, el frontend no las consumía y no había dependencia operativa de la entidad. Se retiraron controlador, entidad y repositorio de ejemplo. No se ejecutó DROP ni se modificaron las tablas históricas. Se conservaron los métodos de infracciones con nombres heredados. La configuración de operación continúa con ddl-auto=none.

Pasaron 63 pruebas en MySQL 8.4.5 aislado, incluidas las 56 de referencia con la expectativa de secuencia invertida y la prueba de denegación movida a una ruta sin declarar. Se verificaron accesos de ADMIN y MODERATOR con sesión OIDC simulada, respuestas 401 y 403, controles históricos de pertenencia, PDF, filtros, clasificación exacta, nulos, años bajos, recibos, duplicaciones y Excel. La copia limpia de Git del backend 5b0257a se ensayó además con la estructura depurada de etapa 6, sin tabla auxiliar y sin filas del respaldo.

En el frontend 2879ef1 pasaron ESLint sin advertencias, TypeScript, comprobación de Axios, Vite y revisión de dist. Se comprobaron en Chrome el cambio de año a mes, filtros de fechas, comparación, modal de expedientes, descarga, navegación por pestañas y ancho de página a 1440 y 390 píxeles. El libro de ensayo se abrió con un lector XLSX independiente. Sus 492 filas no contienen fórmulas y las cifras actuales y series anuales coinciden con el JSON de la misma selección.

## Antes de habilitar

Validar catálogos y límites temporales con Secretaría, comprobar acceso con Google en ensayo detrás de Traefik y revisar los planes con carga concurrente representativa. Verificar índices existentes y aprobar V007 antes de aplicarlo. No hubo despliegue ni acceso a producción. La auditoría y las instrucciones reproducibles están en [rendimiento](rendimiento-dashboard.md).

- [Diccionario de indicadores y fórmulas](diccionario-indicadores-implementados.md)
- [API y filtros](api-dashboard.md)
- [Matriz de permisos](matriz-endpoints-permisos.md)
