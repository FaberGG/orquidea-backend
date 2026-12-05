package com.orquidea.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.ResultSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * RLS (V19): Supabase expone por su API REST las tablas del esquema a roles como anon. Sin políticas, esos roles no
 * deben ver ninguna fila, mientras que el backend, dueño de las tablas, sigue leyendo y escribiendo normalmente.
 */
class DatabaseSecurityTest extends IntegrationTestBase {

    private static final String ROL_PUBLICO = "anon_prueba";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void todasLasTablasTienenRlsActivo() {
        List<String> sinRls = jdbcTemplate.queryForList("""
                SELECT c.relname FROM pg_class c
                WHERE c.relnamespace = current_schema()::regnamespace
                  AND c.relkind IN ('r', 'p')
                  AND NOT c.relrowsecurity
                ORDER BY c.relname""", String.class);

        assertThat(sinRls)
                .as("Toda tabla nueva debe activar RLS en su migración (ALTER TABLE ... ENABLE ROW LEVEL SECURITY)")
                .isEmpty();
    }

    @Test
    void ningunaTablaFuerzaRlsAlDueno() {
        List<String> conForce = jdbcTemplate.queryForList("""
                SELECT c.relname FROM pg_class c
                WHERE c.relnamespace = current_schema()::regnamespace
                  AND c.relforcerowsecurity""", String.class);

        assertThat(conForce).as("FORCE ROW LEVEL SECURITY dejaría al backend sin acceso a sus datos").isEmpty();
    }

    @Test
    void unRolSinPoliticasNoVeFilasAunqueTengaPermisoDeLectura() {
        // El superadministrador inicial existe siempre: lo crea la aplicación al arrancar
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM usuarios", Long.class)).isPositive();

        Long filasVistasPorRolPublico = jdbcTemplate.execute((ConnectionCallback<Long>) conexion -> {
            try (var sentencia = conexion.createStatement()) {
                sentencia.execute("DROP ROLE IF EXISTS " + ROL_PUBLICO);
                sentencia.execute("CREATE ROLE " + ROL_PUBLICO + " NOLOGIN NOSUPERUSER NOBYPASSRLS");
                // Como en Supabase, donde anon recibe SELECT sobre las tablas de public
                sentencia.execute("GRANT USAGE ON SCHEMA " + conexion.getSchema() + " TO " + ROL_PUBLICO);
                sentencia.execute("GRANT SELECT ON usuarios TO " + ROL_PUBLICO);
                try {
                    sentencia.execute("SET ROLE " + ROL_PUBLICO);
                    try (ResultSet filas = sentencia.executeQuery("SELECT count(*) FROM usuarios")) {
                        filas.next();
                        return filas.getLong(1);
                    }
                } finally {
                    sentencia.execute("RESET ROLE");
                    sentencia.execute("DROP OWNED BY " + ROL_PUBLICO);
                    sentencia.execute("DROP ROLE " + ROL_PUBLICO);
                }
            }
        });

        assertThat(filasVistasPorRolPublico).isZero();
    }
}
