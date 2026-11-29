-- Supabase publica por su API REST (Data API) las tablas del esquema public a cualquiera con la anon key, que no es
-- secreta. Con RLS activo y sin políticas, esos roles (anon, authenticated) no ven ni modifican ninguna fila.
-- El backend no se ve afectado: se conecta con el dueño de las tablas, y RLS no se aplica al dueño (no se usa FORCE);
-- en Supabase ese usuario (postgres) además tiene BYPASSRLS. En un PostgreSQL normal (local, Testcontainers) no
-- cambia nada.
--
-- flyway_schema_history se excluye: Flyway la tiene abierta en otra conexión mientras migra, y el ALTER TABLE se
-- quedaría esperando ese bloqueo para siempre. Su RLS lo activa el callback afterMigrate.sql.
--
-- Las tablas de migraciones futuras deben activar RLS en su propia migración
-- (ALTER TABLE ... ENABLE ROW LEVEL SECURITY); DatabaseSecurityTest falla si alguna queda sin él.
DO $$
DECLARE
    tabla regclass;
BEGIN
    FOR tabla IN
        SELECT c.oid::regclass
        FROM pg_class c
        WHERE c.relnamespace = current_schema()::regnamespace
          AND c.relkind IN ('r', 'p')
          AND c.relname <> 'flyway_schema_history'
          AND NOT c.relrowsecurity
    LOOP
        EXECUTE format('ALTER TABLE %s ENABLE ROW LEVEL SECURITY', tabla);
    END LOOP;
END $$;
