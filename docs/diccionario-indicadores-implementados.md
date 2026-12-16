# Indicadores operativos · Etapa 7

Corte según America/Argentina/Buenos_Aires. La respuesta combina tres dimensiones. Los filtros no temporales siempre se aplican a la infracción. Los períodos incluyen ambos extremos. Al elegir el año o mes en curso se limita la fecha final al día de hoy. Si se escriben fechas manualmente se respeta el intervalo solicitado. Usar la misma fracción del año para comparar períodos incompletos.

## General

| Indicador | Fórmula | Eje |
|---|---|---|
| Infracciones | COUNT de infracciones, una vez por ID. Todo el histórico incluye filas sin día utilizable | fecha |
| Evolución | Conteo por año y mes válido hasta el corte. El gráfico anual suma meses. Los años sin filas no se intercalan | fecha |
| Resoluciones fechadas | Conteo de filas con fecha de resolución válida hasta el corte. No acredita firmeza ni cierre | fecha_resolucion, independientemente de fecha |
| Convenios | COUNT de convenios conservados de las infracciones seleccionadas | Fecha de infracción, no de firma |
| Cuotas registradas | COUNT de pagos_cuotas vinculadas a los planes anteriores | Fecha de infracción |
| Variación interanual | 100 × (actual − anterior) / anterior. Sin porcentaje con base cero. Ambos extremos se desplazan un año hacia atrás, ajustando el 29/02 al 28/02 cuando corresponde | Eje de cada tarjeta |

El botón de histórico quita todos los filtros. Sin intervalo no hay comparación automática. La serie mensual se abre desde la barra anual o el selector de granularidad. Los meses sin barra no afirman que el Juzgado estuviera inactivo. Al sumar las series pueden faltar registros sin día válido y días futuros. Una resolución y su infracción pueden estar en años diferentes.

## Gestión judicial

Se aplica el primer catálogo de la etapa 6 con comparación binaria del texto en mayúsculas, sin espacios en los extremos. Se conservan acentos y espacios interiores. Se usan sólo coincidencias completas. El código central es DashboardRules.ACT. No se escribe en el acto original.

| Clase | Expresiones exactas |
|---|---|
| Multa | MULTA |
| Prescripción | PRESCRIPTA, CAUSA PRESCRIPTA, PRESCRIPCION, PRESCRIPCIÓN |
| Nulidad | ACTA NULA |
| Anulación | ANULACION DE ACTA, ANULACIÓN DE ACTA |
| Amonestación | AMONESTADO, AMONESTACION, AMONESTACIÓN |
| Absolución | ABSOLUCION, ABSOLUCIÓN, ABSUELTO |
| Paralización | CAUSA PARALIZADA |
| Pago declarado | PAGADO |
| Ambiguo | PAGO, ANULADA, ACTA SIN EFECTO, AMONESTAR, MULTA - PARADERO, MULTA - PARALIZADA |
| Sin información | Nulo o blanco |
| Sin clasificar | Resto, incluidos NO PAGADO y PAGO PARCIAL |

La clasificación es preliminar. El texto PAGADO no acredita un movimiento. La evolución de resoluciones filtra por su fecha, mientras las distribuciones de actos, tipos y organismos agrupan por fecha de infracción. Cada porcentaje divide por el total de su distribución, incluidos los faltantes. Las barras se escalan respecto de la categoría más frecuente.

**Organismos.** Catálogo inicial de Policía, Policía comunal, Secretaría de Seguridad, Tránsito, Inspección general, Gendarmería y Policía vial. Se compara intervino recortado bajo la colación del esquema, sin usar el campo agente. El catálogo y sus equivalencias requieren aprobación local.

**Tipos.** Combinación de norma de 1 a 5 dígitos, sufijo opcional de barra y 2 a 4 dígitos, y artículo de 1 a 4 dígitos con una letra A–Z opcional. No se expone la descripción. Si falta un componente corresponde «Sin información». Los formatos no previstos o los organismos fuera de la lista se agrupan como «Sin catalogar». El código no implica que la norma haya sido validada jurídicamente.

## Convenios y cuotas

Todas las cuotas del expediente seleccionado participan, aunque venzan fuera del período. Los planes se cuentan una vez, con las cuotas preagrupadas por convenio. Se suman las cantidades declaradas no nulas, nunca importes.

- Marcada, sin marcar y sin estado corresponden respectivamente a estado 1, 0 y NULL. No se presupone el sentido de convenio.estado.
- Todas marcadas exige por lo menos una cuota, igualdad de cantidad registrada y declarada, y todas con estado 1.
- Se señala el plan sin cantidad, con cantidad no positiva o discrepante. Una cuota marcada sin recibo positivo y una sin marcar con recibo positivo son alertas para revisar.
- El calendario agrupa fecha_pago válida como vencimiento programado, incluidos los días futuros. No se usa como fecha de ingreso de dinero.

## Calidad

El denominador de cobertura es el total de infracciones seleccionadas. El numerador excluye ambiguos, sin clasificar y sin información. Sin denominador se muestra un guion. Los faltantes, anomalías y alertas pueden superponerse y no se suman.

Fechas ausentes son NULL. Se señala como inválido un día anterior a 1000, con día cero o sin fin de mes válido según MySQL. El servidor estricto ya impide fechas de calendario imposibles en altas ordinarias. Esta prueba no sustituye el control de importación sobre los literales del respaldo. Se separan días futuros de infracción o resolución y pares de días válidos con resolución anterior. Incompleta significa falta de acta, causa o fecha de infracción. Una resolución ausente no indica por sí sola error ni expediente abierto. Para revisar fechas de infracción nulas o inválidas elegir todo el histórico.
