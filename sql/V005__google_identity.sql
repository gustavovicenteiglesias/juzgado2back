-- MySQL 8.4.5. Apply once after preflight.
ALTER TABLE users
  ADD COLUMN oidc_enabled BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN oidc_issuer VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin,
  ADD COLUMN oidc_sub VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin,
  ADD CONSTRAINT ck_google_pair CHECK (
    (oidc_issuer IS NULL AND oidc_sub IS NULL) OR
    (oidc_issuer IS NOT NULL AND oidc_sub IS NOT NULL AND
     oidc_issuer = 'https://accounts.google.com' AND CHAR_LENGTH(TRIM(oidc_sub)) > 0)),
  ADD UNIQUE KEY uq_google_identity (oidc_issuer, oidc_sub),
  ADD UNIQUE KEY uq_login_email ((LOWER(TRIM(email))));

CREATE TABLE access_events (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  occurred_at TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6),
  actor VARCHAR(288) NOT NULL,
  event_type VARCHAR(32) NOT NULL,
  account_id BIGINT NOT NULL,
  role_id INT,
  INDEX ix_access_account (account_id, id)
);

CREATE TRIGGER access_created AFTER INSERT ON users FOR EACH ROW
  INSERT INTO access_events(actor,event_type,account_id)
  VALUES(USER(),IF(NEW.oidc_enabled,'created_enabled','created_disabled'),NEW.id);

CREATE TRIGGER access_changed AFTER UPDATE ON users FOR EACH ROW
  INSERT INTO access_events(actor,event_type,account_id)
  SELECT USER(),IF(NEW.oidc_enabled,'enabled','disabled'),NEW.id
  WHERE OLD.oidc_enabled <> NEW.oidc_enabled
  UNION ALL SELECT USER(),'identity_changed',NEW.id
  WHERE NOT (OLD.oidc_sub <=> NEW.oidc_sub) OR NOT (OLD.oidc_issuer <=> NEW.oidc_issuer)
     OR NOT (OLD.email <=> NEW.email);

CREATE TRIGGER access_granted AFTER INSERT ON user_roles FOR EACH ROW
  INSERT INTO access_events(actor,event_type,account_id,role_id)
  VALUES(USER(),'granted',NEW.user_id,NEW.role_id);

CREATE TRIGGER access_revoked AFTER DELETE ON user_roles FOR EACH ROW
  INSERT INTO access_events(actor,event_type,account_id,role_id)
  VALUES(USER(),'revoked',OLD.user_id,OLD.role_id);

CREATE TRIGGER access_reassigned AFTER UPDATE ON user_roles FOR EACH ROW
  INSERT INTO access_events(actor,event_type,account_id,role_id)
  VALUES(USER(),'revoked',OLD.user_id,OLD.role_id),(USER(),'granted',NEW.user_id,NEW.role_id);
