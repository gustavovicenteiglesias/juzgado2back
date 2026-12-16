-- Sólo en un laboratorio vacío. Identificadores, fechas, textos y valores ficticios.
SET SESSION cte_max_recursion_depth=16000;
INSERT INTO infracciones(id,causa,acta,fecha,fecha_resolucion,acto_resolutorio,valor,intervino,articulo,ley_ordenanza)
WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<15801)
SELECT 100000+n, CONCAT('LAB-',LPAD(n,6,'0')), CONCAT('TEST-',n),
       IF(n<=42,NULL,DATE_ADD('2012-01-01', INTERVAL MOD(n*97+MOD(n,17)*n,5400) DAY)),
       IF(n<=4841,DATE_ADD('2012-01-01',INTERVAL (MOD(n*97+MOD(n,17)*n,5400)+14) DAY),NULL),
       ELT(1+MOD(n,17),'MULTA','MULTA','MULTA','ACTA NULA','PAGADO','PAGO','NO PAGADO',
            'PAGO PARCIAL',NULL,'PRESCRIPTA','ABSOLUCIÓN','AMONESTADO','CAUSA PARALIZADA',
            'ANULACIÓN DE ACTA','PAGADO','AMONESTADO','PRESCRIPTA'),
       ELT(1+MOD(n,6),'100.00','0','1,25',NULL,'SIN DATO','12.345'),
       IF(n<=12000,ELT(1+MOD(n,9),'TRANSITO','TRANSITO','POLICIA','POLICIA COMUNAL',
           'SECRETARIA DE SEGURIDAD','TRANSITO','GENDARMERIA','POLICIA VIAL','INSPECCION GENERAL'),NULL),
       ELT(1+MOD(n,7),'40','40','48','51','77','68','36'),'24449'
FROM seq;

INSERT INTO convenio(id,fk_infracciones,anticipo,cant_cuotas,valor_cuota,estado,nro_recibo)
WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<191)
SELECT 200000+n,100000+n,CASE WHEN n<=5 THEN NULL WHEN n<=21 THEN 10 ELSE 0 END,
       CASE WHEN n=191 THEN 3 WHEN n=190 THEN 10 WHEN n<=60 THEN 5 ELSE 4 END,
       IF(n=1,33.333,25),0,IF(n=6,700001,NULL) FROM seq;

INSERT INTO pagos_cuotas(id,fk_convenio,fecha_pago,estado,nro_recibo)
WITH RECURSIVE seq(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<820)
SELECT 300000+n,200000+IF(n<=300,1+FLOOR((n-1)/5),61+FLOOR((n-301)/4)),
       DATE_ADD(IF(n<=13 OR n>793,'2027-01-01','2024-01-01'),INTERVAL (30*MOD(n,24)) DAY),
       n<=165,CASE WHEN n<=5 THEN 800001 WHEN n IN (7,9) THEN 800000+n-1
       WHEN n<=141 OR n IN (166,167) THEN 800000+n ELSE NULL END FROM seq;
