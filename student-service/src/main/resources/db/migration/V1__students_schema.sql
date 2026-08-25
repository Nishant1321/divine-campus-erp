CREATE TABLE IF NOT EXISTS students (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       VARCHAR(50)  NOT NULL,
    student_code    VARCHAR(50)  NOT NULL,
    name            VARCHAR(150) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    mobile          VARCHAR(20),
    course_id       BIGINT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_students_tenant_code UNIQUE (tenant_id, student_code)
);

CREATE INDEX IF NOT EXISTS idx_students_tenant_id ON students(tenant_id);
