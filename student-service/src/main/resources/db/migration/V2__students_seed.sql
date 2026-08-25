INSERT INTO students (tenant_id, student_code, name, email, mobile, course_id) VALUES
    ('COLLEGE001', 'STU-A-001', 'Rahul', 'rahul@collegeA.com', '9000000001', NULL),
    ('COLLEGE001', 'STU-A-002', 'Amit', 'amit@collegeA.com', '9000000002', NULL),
    ('COLLEGE002', 'STU-B-001', 'John', 'john@collegeB.com', '9000000003', NULL),
    ('COLLEGE002', 'STU-B-002', 'David', 'david@collegeB.com', '9000000004', NULL),
    ('COLLEGE003', 'STU-C-001', 'Priya', 'priya@collegeC.com', '9000000005', NULL)
ON CONFLICT (tenant_id, student_code) DO NOTHING;
