package com.abhi.employment;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.*;

@EnabledIf("migrationTestEnabled")
class MySqlSchemaMigrationTest {
    static boolean migrationTestEnabled() {
        return "true".equals(TestEnvironment.worknexusSetting("MYSQL_MIGRATION_TEST"));
    }

    private DriverManagerDataSource disposableSchema(String variable, String schema) {
        String url = TestEnvironment.worknexusSetting(variable);
        assertThat(url).matches("jdbc:mysql://(127[.]0[.]0[.]1|localhost):[0-9]+/" + schema);
        var ds = new DriverManagerDataSource(url, TestEnvironment.worknexusSetting("MIGRATION_TEST_USER"),
                TestEnvironment.worknexusSetting("MIGRATION_TEST_PASSWORD"));
        assertThat(new JdbcTemplate(ds).queryForObject("select database()", String.class)).isEqualTo(schema);
        return ds;
    }

    @Test
    void freshSchemaHasUniqueEmailAndRestrictiveForeignKeys() {
        var ds = disposableSchema("FRESH_TEST_URL", "ems_m3_fresh");
        var flyway = Flyway.configure().dataSource(ds).load();
        flyway.migrate();
        flyway.validate();
        var db = new JdbcTemplate(ds);
        var tx = new org.springframework.transaction.support.TransactionTemplate(
                new org.springframework.jdbc.datasource.DataSourceTransactionManager(ds));
        tx.executeWithoutResult(status -> {
            status.setRollbackOnly();
            db.update("insert into departments (id,name) values (42,'Migration fixture')");
            db.update("insert into employees (first_name,last_name,email_id,status,department_id) " +
                    "values ('Test','Person','fresh@example.test','ACTIVE',42)");
            assertThatThrownBy(() -> db.update("delete from departments where id=42"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> db.update("insert into employees (first_name,last_name,email_id,status) " +
                    "values ('Test','Duplicate','fresh@example.test','ACTIVE')"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(db.queryForObject("select count(*) from employees where department_id=42", Integer.class)).isOne();
        });
    }

    @Test
    void restoredLegacyAccountKeepsItsAccessAndBusinessData() {
        var ds = disposableSchema("RESTORE_TEST_URL", "ems_m3_restore");
        var db = new JdbcTemplate(ds);
        assertThat(db.queryForList("select username from users", String.class)).containsExactly("fixture");
        assertThat(db.queryForList("select email_id from employees", String.class)).containsExactly("fixture@example.test");
        var flyway = Flyway.configure().dataSource(ds).baselineVersion("1").load();
        if (db.queryForObject("select count(*) from information_schema.tables where table_schema=database() " +
                "and table_name='flyway_schema_history'", Integer.class) == 0) {
            assertThat(db.queryForList("show tables", String.class)).containsExactlyInAnyOrder("departments","employees","users");
            flyway.baseline();
        }
        flyway.migrate();
        flyway.validate();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(db.queryForObject("select count(*) from users where enabled and not pending_approval " +
                "and employee_id is null", Integer.class)).isOne();
        assertThat(db.queryForObject("select count(*) from employees e join departments d on e.department_id=d.id " +
                "where e.salary=72000 and d.name='Fixture Department'", Integer.class)).isOne();
    }
}
