-- The official entrypoint creates juzgado_test and fixture first.
CREATE DATABASE juzgado_demo CHARACTER SET utf8mb4;
GRANT SELECT,INSERT,UPDATE,DELETE ON juzgado_demo.* TO 'fixture'@'%';
USE juzgado_demo;
SOURCE /lab/schema.sql
SOURCE /lab/v005.sql
SOURCE /lab/v007.sql
SOURCE /lab/volume.sql
INSERT INTO roles (id,name) VALUES (1,'ROLE_ADMIN');
INSERT INTO users (id,username,email,password,oidc_enabled) VALUES (1,'Ensayo','lab@example.invalid','!',1);
INSERT INTO user_roles (user_id,role_id) VALUES (1,1);
INSERT INTO infracciones (id,causa,nombre,titular_nombre,fecha,fecha_resolucion,articulo,
    ley_ordenanza,acta,acto_resolutorio,descripcion,valor,unidad_valor)
VALUES (700001,'LAB-001','Prueba sintética','Prueba sintética','2024-02-29','2024-03-01',
    '12','24449','LAB','MULTA','SIN VALIDEZ','100.50',1);
INSERT INTO convenio (id,anticipo,cant_cuotas,valor_cuota,fk_infracciones,estado) VALUES (700001,10,1,90.50,700001,0);
INSERT INTO pagos_cuotas(id,estado,fecha_pago,fk_convenio) VALUES (700001,0,'2024-04-01',700001);
