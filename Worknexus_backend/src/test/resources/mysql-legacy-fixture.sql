INSERT INTO departments (id, name) VALUES (1, 'Fixture Department');
INSERT INTO employees (first_name, last_name, email_id, salary, status, department_id)
VALUES ('Fixture', 'Employee', 'fixture@example.test', 72000, 'ACTIVE', 1);
INSERT INTO users (username, email, password, role, enabled)
VALUES ('fixture', 'fixture@example.test', 'test-fixture-only', 'ROLE_EMPLOYEE', 1);
