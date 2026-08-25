CREATE TABLE IF NOT EXISTS courses (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       VARCHAR(50)  NOT NULL,
    course_code     VARCHAR(50)  NOT NULL,
    course_name     VARCHAR(150) NOT NULL,
    duration        INTEGER      NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_courses_tenant_code UNIQUE (tenant_id, course_code)
);

CREATE INDEX IF NOT EXISTS idx_courses_tenant_id ON courses(tenant_id);
