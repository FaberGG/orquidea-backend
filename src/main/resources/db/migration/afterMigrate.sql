-- Callback de Flyway: corre después de cada migrate, cuando Flyway ya soltó su tabla de historial.
-- Activa RLS en flyway_schema_history (ver V19__habilitar_rls.sql), que no se puede hacer desde una migración.
-- Solo hace el ALTER la primera vez; en los arranques siguientes solo consulta el catálogo.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_class
               WHERE relnamespace = current_schema()::regnamespace
                 AND relname = 'flyway_schema_history'
                 AND NOT relrowsecurity) THEN
        ALTER TABLE flyway_schema_history ENABLE ROW LEVEL SECURITY;
    END IF;
END $$;
