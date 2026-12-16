# API del panel de gestión

El dashboard consume GET con sesión local Google OIDC vigente. ADMIN y MODERATOR tienen acceso de lectura y exportación. Las solicitudes anónimas reciben 401 y los perfiles USER y PRENSA reciben 403. Se conservan las comprobaciones por solicitud de la etapa 5. No hay endpoints de escritura ni cambios de CSRF.

| GET | Resultado |
|---|---|
| /api/dashboard | JSON con filtros aplicados, corte, métricas actuales y anteriores, series y distribuciones |
| /api/dashboard/opciones | Catálogos de organismo y acto y códigos de tipo disponibles para todo el histórico |
| /api/dashboard/excel | Libro XLSX de agregados de la misma consulta. Sin IDs, macros, vínculos ni fórmulas ejecutables |
| /api/dashboard/expedientes | Sólo IDs internos de los expedientes de la cohorte de infracciones, en orden descendente. Devuelve 20 como máximo por página. No se incluyen en las estadísticas |

## Contrato

Ejemplo de período equivalente de enero de 2025 con clasificación Multa

```http
GET /api/dashboard?desde=2025-01-01&hasta=2025-01-31&acto=Multa
```

Omitir desde y hasta para consultar el histórico completo. Si se indica una fecha se exige la otra, ambas ISO y ordenadas, entre 2012 y 2100. Año y mes son atajos de la interfaz que producen este par de fechas. Comparación disponible desde 2013. El período previo mantiene los demás filtros. Los parámetros opcionales organismo, tipo y acto se envían codificados en UTF-8. Usar los rótulos de opciones. Los tipos deben ajustarse al patrón documentado. Un código válido sin coincidencias produce una distribución vacía. El parámetro page del detalle comienza en cero y admite hasta 1.000.000. Parámetros reconocidos con formato inválido se rechazan con 400.

| Propiedad | Significado |
|---|---|
| filters, corte | Selección y día local de consulta |
| metrics | Conteos numéricos de infracciones, resoluciones, planes, cuotas, clasificadas y calidad |
| previous | Conteos del intervalo desplazado un año, sin clasificadas. Objeto vacío sin comparación |
| infractions, resolutions, scheduled | Mapas de mes AAAA-MM a cantidad, orden cronológico, sin rellenar meses |
| acts, organisms, types | Mapas de etiqueta segura a cantidad, en orden decreciente |

Para abrir el detalle, usar los mismos filtros y page. El enlace de cada ID abre /infracciones/{id} con los permisos habituales. Los listados siguen siendo sensibles y no deben exportarse como parte de los agregados. La navegación parte del total de infracciones. La evolución por fecha de resolución no se reutiliza como filtro de fecha de infracción.

El libro vuelve a consultar MySQL al descargar. Cada solicitud se procesa en una transacción de lectura. Una edición concurrente entre la consulta en pantalla y la exportación puede cambiar los conteos. Las fórmulas están en el [diccionario](diccionario-indicadores-implementados.md).
