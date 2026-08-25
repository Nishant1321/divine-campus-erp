-- Sample seed data (also applied by service Flyway migrations)
-- Password for all users: password

INSERT INTO roles (name, description) VALUES
    ('SUPER_ADMIN', 'Platform administrator'),
    ('TENANT_ADMIN', 'College / organization administrator'),
    ('USER', 'Read-only student viewer');

INSERT INTO tenants (tenant_code, tenant_name, email, status) VALUES
    ('PLATFORM', 'ERP Platform', 'superadmin@erp.local', 'ACTIVE'),
    ('COLLEGE001', 'ABC College', 'admin@collegeA.com', 'ACTIVE'),
    ('COLLEGE002', 'XYZ College', 'admin@collegeB.com', 'ACTIVE'),
    ('COLLEGE003', 'PQR College', 'admin@collegeC.com', 'ACTIVE');
