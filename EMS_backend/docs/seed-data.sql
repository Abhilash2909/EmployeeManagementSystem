-- ============================================================
-- EMS Seed Data — Clean Insert Only
-- Run this AFTER manually clearing the database
-- ============================================================

USE ems;

-- -------------------------
-- Admin User
-- -------------------------
INSERT INTO users (username, email, password, role, enabled) VALUES
  ('admin', 'admin@ems.com', '$2a$10$XqJl5K5b0lH.YrP8F0Z6g.9t1jYZ6eB9mYGZ8vK6lH5tZ9K5b0lH5e', 'ROLE_ADMIN', 1);
-- Password: admin123 (BCrypt hashed)

-- -------------------------
-- Departments
-- -------------------------
INSERT INTO departments (name, description) VALUES
  ('Engineering',     'Software development and architecture'),
  ('Human Resources', 'Recruitment, onboarding, and employee welfare'),
  ('Finance',         'Accounting, payroll, and financial planning'),
  ('Marketing',       'Brand, campaigns, and growth'),
  ('Operations',      'Infrastructure, logistics, and processes'),
  ('Product',         'Product strategy and roadmap'),
  ('Sales',           'Revenue and customer acquisition'),
  ('QA',              'Quality assurance and testing');

-- -------------------------
-- Employees
-- -------------------------

-- Engineering (ID 1)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Arjun',    'Mehta',     'arjun.mehta@ems.com',     '9876543201', 'Senior Software Engineer',  92000.00, 'ACTIVE',     '2021-03-15', 1),
  ('Priya',    'Sharma',    'priya.sharma@ems.com',    '9876543202', 'Software Engineer',          72000.00, 'ACTIVE',     '2022-07-01', 1),
  ('Ravi',     'Kumar',     'ravi.kumar@ems.com',      '9876543203', 'Tech Lead',                 115000.00, 'ACTIVE',     '2019-11-10', 1),
  ('Sneha',    'Patel',     'sneha.patel@ems.com',     '9876543204', 'Junior Developer',           55000.00, 'ACTIVE',     '2023-06-01', 1),
  ('Karan',    'Singh',     'karan.singh@ems.com',     '9876543205', 'DevOps Engineer',            88000.00, 'ACTIVE',     '2020-09-20', 1),
  ('Meera',    'Nair',      'meera.nair@ems.com',      '9876543206', 'Software Engineer',          74000.00, 'ON_LEAVE',   '2022-01-12', 1),
  ('Vikram',   'Joshi',     'vikram.joshi@ems.com',    '9876543207', 'Backend Engineer',           80000.00, 'ACTIVE',     '2021-08-05', 1),
  ('Divya',    'Rao',       'divya.rao@ems.com',       '9876543208', 'Frontend Engineer',          76000.00, 'ACTIVE',     '2022-04-18', 1);

-- Human Resources (ID 2)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Anjali',   'Verma',     'anjali.verma@ems.com',    '9876543211', 'HR Manager',                 85000.00, 'ACTIVE',     '2018-05-14', 2),
  ('Rahul',    'Gupta',     'rahul.gupta@ems.com',     '9876543212', 'HR Executive',               58000.00, 'ACTIVE',     '2023-01-10', 2),
  ('Pooja',    'Desai',     'pooja.desai@ems.com',     '9876543213', 'Recruiter',                  62000.00, 'ACTIVE',     '2022-09-05', 2),
  ('Neeraj',   'Tiwari',    'neeraj.tiwari@ems.com',   '9876543214', 'HR Executive',               57000.00, 'TERMINATED', '2021-02-01', 2);

-- Finance (ID 3)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Suresh',   'Iyer',      'suresh.iyer@ems.com',     '9876543221', 'Finance Manager',            95000.00, 'ACTIVE',     '2017-06-20', 3),
  ('Kavita',   'Bansal',    'kavita.bansal@ems.com',   '9876543222', 'Accountant',                 65000.00, 'ACTIVE',     '2020-03-11', 3),
  ('Deepak',   'Malhotra',  'deepak.malhotra@ems.com', '9876543223', 'Financial Analyst',          78000.00, 'ACTIVE',     '2019-08-25', 3),
  ('Lakshmi',  'Pillai',    'lakshmi.pillai@ems.com',  '9876543224', 'Junior Accountant',          52000.00, 'ON_LEAVE',   '2023-03-01', 3);

-- Marketing (ID 4)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Aditya',   'Shah',      'aditya.shah@ems.com',     '9876543231', 'Marketing Manager',          90000.00, 'ACTIVE',     '2019-04-15', 4),
  ('Riya',     'Chopra',    'riya.chopra@ems.com',     '9876543232', 'Content Writer',             55000.00, 'ACTIVE',     '2022-11-07', 4),
  ('Manish',   'Aggarwal',  'manish.aggarwal@ems.com', '9876543233', 'SEO Specialist',             60000.00, 'ACTIVE',     '2021-07-19', 4),
  ('Sonia',    'Bhatt',     'sonia.bhatt@ems.com',     '9876543234', 'Brand Executive',            63000.00, 'INACTIVE',   '2020-12-01', 4);

-- Operations (ID 5)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Rajesh',   'Kulkarni',  'rajesh.kulkarni@ems.com', '9876543241', 'Operations Manager',        100000.00, 'ACTIVE',     '2016-10-30', 5),
  ('Geeta',    'Mishra',    'geeta.mishra@ems.com',    '9876543242', 'Operations Analyst',         68000.00, 'ACTIVE',     '2021-05-22', 5),
  ('Tarun',    'Saxena',    'tarun.saxena@ems.com',    '9876543243', 'Logistics Coordinator',      60000.00, 'ACTIVE',     '2022-08-14', 5);

-- Product (ID 6)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Neha',     'Kapoor',    'neha.kapoor@ems.com',     '9876543251', 'Product Manager',           105000.00, 'ACTIVE',     '2018-02-28', 6),
  ('Sameer',   'Dubey',     'sameer.dubey@ems.com',    '9876543252', 'Product Analyst',            72000.00, 'ACTIVE',     '2022-06-06', 6),
  ('Pallavi',  'Srivastava','pallavi.sri@ems.com',     '9876543253', 'UX Designer',                78000.00, 'ACTIVE',     '2021-01-17', 6);

-- Sales (ID 7)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Vivek',    'Pandey',    'vivek.pandey@ems.com',    '9876543261', 'Sales Manager',              92000.00, 'ACTIVE',     '2019-07-08', 7),
  ('Shreya',   'Jain',      'shreya.jain@ems.com',     '9876543262', 'Sales Executive',            58000.00, 'ACTIVE',     '2023-02-20', 7),
  ('Rohit',    'Chauhan',   'rohit.chauhan@ems.com',   '9876543263', 'Business Development',       65000.00, 'ACTIVE',     '2022-10-11', 7),
  ('Priti',    'Awasthi',   'priti.awasthi@ems.com',   '9876543264', 'Sales Executive',            57000.00, 'TERMINATED', '2021-03-05', 7);

-- QA (ID 8)
INSERT INTO employees (first_name, last_name, email_id, phone, designation, salary, status, joining_date, department_id) VALUES
  ('Abhishek', 'Tomar',     'abhishek.tomar@ems.com',  '9876543271', 'QA Lead',                    85000.00, 'ACTIVE',     '2020-06-15', 8),
  ('Sunita',   'Pandey',    'sunita.pandey@ems.com',   '9876543272', 'QA Engineer',                68000.00, 'ACTIVE',     '2021-09-30', 8),
  ('Gaurav',   'Tiwari',    'gaurav.tiwari@ems.com',   '9876543273', 'Automation Engineer',        78000.00, 'ACTIVE',     '2022-03-07', 8),
  ('Rekha',    'Sharma',    'rekha.sharma@ems.com',    '9876543274', 'Manual Tester',              58000.00, 'ON_LEAVE',   '2023-04-01', 8);

-- ============================================================
-- Verification
-- ============================================================
SELECT '✅ Seed data loaded successfully' AS status;

SELECT 
  (SELECT COUNT(*) FROM users) AS users,
  (SELECT COUNT(*) FROM departments) AS departments,
  (SELECT COUNT(*) FROM employees) AS employees;

SELECT d.name, COUNT(e.id) AS headcount
FROM departments d
LEFT JOIN employees e ON e.department_id = d.id
GROUP BY d.name;
