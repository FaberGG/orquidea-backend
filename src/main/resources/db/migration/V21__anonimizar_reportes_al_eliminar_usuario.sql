-- Eliminación de cuenta (requisito de App Store 5.1.1(v) y Google Play): al borrar un usuario sus reportes de
-- avistamiento se conservan como anónimos (política de datos E-03). El autor queda en NULL y la API lo muestra como
-- "Anónimo"; si el usuario eliminado había revisado reportes, se conserva la revisión sin revisor.
ALTER TABLE reportes_avistamiento ALTER COLUMN autor_id DROP NOT NULL;

ALTER TABLE reportes_avistamiento DROP CONSTRAINT fk_reportes_autor;
ALTER TABLE reportes_avistamiento
    ADD CONSTRAINT fk_reportes_autor FOREIGN KEY (autor_id) REFERENCES usuarios (id) ON DELETE SET NULL;

ALTER TABLE reportes_avistamiento DROP CONSTRAINT fk_reportes_revisor;
ALTER TABLE reportes_avistamiento
    ADD CONSTRAINT fk_reportes_revisor FOREIGN KEY (revisor_id) REFERENCES usuarios (id) ON DELETE SET NULL;
