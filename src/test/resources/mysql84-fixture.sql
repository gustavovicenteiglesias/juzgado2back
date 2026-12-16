-- Synthetic compatibility fixture for a fresh juzgado_test instance only.
CREATE TABLE infracciones (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  causa VARCHAR(255), acta VARCHAR(255), acto_resolutorio VARCHAR(255), agente VARCHAR(255),
  articulo VARCHAR(255), chasis VARCHAR(255), codigo_postal VARCHAR(255), descripcion VARCHAR(255),
  direccion VARCHAR(255), dni VARCHAR(255), dominio VARCHAR(255), fecha DATE, fecha_resolucion DATE,
  inciso VARCHAR(255), ley_ordenanza VARCHAR(255), localidad VARCHAR(255), lugar VARCHAR(255),
  motor VARCHAR(255), nombre VARCHAR(255), provincia VARCHAR(255), unidad_valor FLOAT,
  valor VARCHAR(255), vehiculo VARCHAR(255), comentario VARCHAR(255), intervino VARCHAR(255),
  titular_codigo_postal VARCHAR(255), titular_nombre VARCHAR(255), titular_direccion VARCHAR(255),
  titular_localidad VARCHAR(255), titular_provincia VARCHAR(255), titular_dni VARCHAR(255),
  observaciones_entrega VARCHAR(500)
);
CREATE TABLE convenio (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  anticipo FLOAT, cant_cuotas INT, valor_cuota FLOAT, nro_recibo BIGINT, estado BIT,
  fk_infracciones BIGINT NOT NULL UNIQUE,
  FOREIGN KEY (fk_infracciones) REFERENCES infracciones(id)
);
CREATE TABLE pagos_cuotas (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  fecha_pago DATE, nro_recibo BIGINT, estado BIT, fk_convenio BIGINT NOT NULL,
  FOREIGN KEY (fk_convenio) REFERENCES convenio(id)
);
CREATE TABLE entrega (id BIGINT AUTO_INCREMENT PRIMARY KEY, nombre VARCHAR(100) NOT NULL);
CREATE TABLE infracciones_entregas (
  infraccion_id BIGINT NOT NULL, entrega_id BIGINT NOT NULL,
  PRIMARY KEY (infraccion_id, entrega_id),
  FOREIGN KEY (infraccion_id) REFERENCES infracciones(id),
  FOREIGN KEY (entrega_id) REFERENCES entrega(id)
);
CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(20) UNIQUE,
  email VARCHAR(50) UNIQUE, password VARCHAR(120)
);
CREATE TABLE roles (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(20));
CREATE TABLE user_roles (
  user_id BIGINT NOT NULL, role_id INT NOT NULL, PRIMARY KEY (user_id, role_id),
  FOREIGN KEY (user_id) REFERENCES users(id), FOREIGN KEY (role_id) REFERENCES roles(id)
);
CREATE TABLE tutorials (
  id BIGINT PRIMARY KEY, title VARCHAR(255), description VARCHAR(255), published BIT NOT NULL
);
CREATE TABLE tutorials_seq (next_val BIGINT NOT NULL);
INSERT INTO tutorials_seq VALUES (1);
