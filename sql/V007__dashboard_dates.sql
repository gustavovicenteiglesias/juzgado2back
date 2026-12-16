-- Revisión manual. Comprobar índices equivalentes antes de aplicar una sola vez.
-- Exclusivamente en ensayo hasta autorizar la ventana de mantenimiento.
ALTER TABLE infracciones
  ADD INDEX ix_infracciones_fecha (fecha),
  ADD INDEX ix_infracciones_resolucion (fecha_resolucion),
  ALGORITHM=INPLACE, LOCK=NONE;
