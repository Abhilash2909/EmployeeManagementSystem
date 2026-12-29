# MySQL schema migrations

Flyway applies V1 through V4 to an empty MySQL 8 schema. Hibernate validates the mapped schema at startup. V3 adds leave assignments, balances, requests and decisions. V4 adds account-bound leave previews and their confirmation records. For local development on Windows, use Java 21 and run `mvn clean verify` and `mvn spring-boot:run` in Worknexus_backend.

An unconfirmed preview stops accepting confirmations after ten minutes. Expired, unconfirmed rows are removed when the employee creates another preview or their employee record is deleted. Confirmed previews retain the request link so retries can return the saved result.

## Upgrade an existing installation

1. Take a MySQL backup and restore it into a different, isolated schema or instance. Use a dedicated account restricted to the copy. Compare row counts, columns, types, defaults, indexes and foreign keys.
2. Compare the restored schema against the migrations. A pre-approval installation with only the V1 schema uses baseline version 1. An installation with both V2 columns and their constraints already present uses baseline version 2. Verify that department deletion is restricted and that the user-to-employee link is unique. If the schema is only partially upgraded or otherwise differs, stop and reconcile the copy before marking it as a baseline.
3. On that verified copy only, set `SPRING_FLYWAY_BASELINE_ON_MIGRATE=true` and `SPRING_FLYWAY_BASELINE_VERSION` to the version determined above for one startup. Confirm the target URL first. Unset both settings afterwards and restart.
4. Verify Flyway history, account state, login, counts, relationships and delete rules. V2 leaves existing enabled accounts active and unlinked. Signups still require admin approval. Review and link existing users individually. V3 starts with empty leave history. An admin assigns reviewers in the browser.
5. Keep the original available for rollback pending a separate cutover. MySQL schema changes can commit independently, so recover a failed rehearsal from the backup.

## Repeat the synthetic check

Use a disposable MySQL 8 instance. Create empty `ems_m3_fresh`, `ems_m3_legacy` and `ems_m3_restore` schemas. Import V1 and the test fixture into `ems_m3_legacy`, dump that schema without CREATE DATABASE or USE statements, and restore into `ems_m3_restore`.

Set `WORKNEXUS_MYSQL_MIGRATION_TEST=true`, `WORKNEXUS_FRESH_TEST_URL=jdbc:mysql://127.0.0.1:3306/ems_m3_fresh`, `WORKNEXUS_RESTORE_TEST_URL=jdbc:mysql://127.0.0.1:3306/ems_m3_restore`, `WORKNEXUS_MIGRATION_TEST_USER` and `WORKNEXUS_MIGRATION_TEST_PASSWORD`. Adjust the port to the disposable instance. Run `mvn -Dtest=MySqlSchemaMigrationTest test`.

For the leave transaction tests, create a fresh disposable schema named `ems_leave_test` or `ems_leave_test_<suffix>`. Set `WORKNEXUS_LEAVE_MYSQL_URL` to its loopback JDBC URL, such as `jdbc:mysql://127.0.0.1:3306/ems_leave_test`, and set `WORKNEXUS_LEAVE_MYSQL_USER` and `WORKNEXUS_LEAVE_MYSQL_PASSWORD`. Run `mvn -Dtest=LeaveFlowTest test`. The suite requires empty employee and account tables at startup and modifies its synthetic fixtures between tests. With no MySQL test URL, it runs against an isolated H2 database.

API errors return status, error, message, path and timestamp. Invalid input returns 400, authentication failures return 401, access denials return 403, missing records return 404 and conflicting data returns 409. Field validation can include validationErrors. Unexpected failures use a generic message.

The previous `EMS_*` test variables remain accepted. The `WORKNEXUS_*` variables take precedence when present.
