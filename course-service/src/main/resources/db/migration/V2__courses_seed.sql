INSERT INTO courses (tenant_id, course_code, course_name, duration, status) VALUES
    ('COLLEGE001', 'CS101', 'Computer Science', 48, 'ACTIVE'),
    ('COLLEGE001', 'MBA101', 'Business Administration', 24, 'ACTIVE'),
    ('COLLEGE002', 'IT201', 'Information Technology', 36, 'ACTIVE'),
    ('COLLEGE002', 'EE201', 'Electrical Engineering', 48, 'ACTIVE'),
    ('COLLEGE003', 'ME301', 'Mechanical Engineering', 48, 'ACTIVE')
ON CONFLICT (tenant_id, course_code) DO NOTHING;
