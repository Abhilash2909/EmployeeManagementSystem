CREATE TABLE leave_previews (
    id CHAR(36) PRIMARY KEY,
    account_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    preview_balance INTEGER NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    request_id BIGINT UNIQUE,
    CONSTRAINT fk_leave_preview_employee FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_leave_preview_request FOREIGN KEY (request_id) REFERENCES leave_requests(id) ON DELETE CASCADE
);

CREATE INDEX ix_leave_preview_cleanup ON leave_previews(employee_id, request_id, expires_at);
