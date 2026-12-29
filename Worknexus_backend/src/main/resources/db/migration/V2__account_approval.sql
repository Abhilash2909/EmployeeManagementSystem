ALTER TABLE users
    ADD COLUMN pending_approval BIT(1) NOT NULL DEFAULT 0,
    ADD COLUMN employee_id BIGINT UNIQUE,
    ADD CONSTRAINT fk_account_employee FOREIGN KEY (employee_id) REFERENCES employees(id);
