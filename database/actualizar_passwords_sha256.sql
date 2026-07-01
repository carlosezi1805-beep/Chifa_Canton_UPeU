-- =============================================================
-- CHIFA CANTON 2026 - ACTUALIZAR CONTRASEÑAS A SHA-256
-- Ejecutar una sola vez si la tabla USUARIOS todavía tiene contraseñas
-- en texto plano como '123456'.
--
-- Hash SHA-256 de 123456:
-- 8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92
-- =============================================================

UPDATE USUARIOS
SET CONTRASENA = '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92'
WHERE CONTRASENA = '123456';

COMMIT;
