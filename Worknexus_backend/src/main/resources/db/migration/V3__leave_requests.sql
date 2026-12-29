CREATE TABLE leave_assignments (
    employee_id BIGINT PRIMARY KEY,
    reviewer_id BIGINT NOT NULL,
    CONSTRAINT fk_leave_assignment_employee FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE,
    CONSTRAINT fk_leave_assignment_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(id)
);

CREATE TABLE leave_balances (
    employee_id BIGINT NOT NULL,
    leave_year INTEGER NOT NULL,
    remaining_days INTEGER NOT NULL CHECK (remaining_days >= 0),
    PRIMARY KEY (employee_id, leave_year),
    CONSTRAINT fk_leave_balance_employee FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE CASCADE
);

CREATE TABLE leave_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT,
    employee_reference BIGINT NOT NULL,
    employee_name VARCHAR(101) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    days INTEGER NOT NULL CHECK (days > 0),
    status VARCHAR(8) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT fk_leave_request_employee FOREIGN KEY (employee_id) REFERENCES employees(id) ON DELETE SET NULL,
    CONSTRAINT chk_leave_date_order CHECK (start_date <= end_date)
);

CREATE INDEX ix_leave_request_employee_dates ON leave_requests(employee_id, start_date, end_date);
CREATE INDEX ix_leave_assignment_reviewer ON leave_assignments(reviewer_id);

CREATE TABLE leave_decisions (
    request_id BIGINT PRIMARY KEY,
    reviewer_id BIGINT NOT NULL,
    outcome VARCHAR(8) NOT NULL CHECK (outcome IN ('APPROVED', 'REJECTED')),
    decided_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_leave_decision_request FOREIGN KEY (request_id) REFERENCES leave_requests(id),
    CONSTRAINT fk_leave_decision_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(id)
);
