-- ProManage DB Schema
-- Matches the Java ProjectDAO column names exactly

-- Drop tables if they exist (in correct order due to foreign keys)
DROP TABLE IF EXISTS schedule_entries CASCADE;
DROP TABLE IF EXISTS schedules CASCADE;
DROP TABLE IF EXISTS projects CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- Drop sequence if it exists
DROP SEQUENCE IF EXISTS project_id_seq;

-- =====================================================
-- Table: users
-- Stores login credentials and roles
-- =====================================================
CREATE TABLE users (
    id            SERIAL        PRIMARY KEY,
    username      VARCHAR(50)   UNIQUE NOT NULL,
    password_hash VARCHAR(255)  NOT NULL,        -- BCrypt hashed
    role          VARCHAR(20)   NOT NULL DEFAULT 'VIEWER', -- ADMIN or VIEWER
    full_name     VARCHAR(100),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Default accounts (BCrypt cost 10 hashes)
-- admin password: admin123  | viewer password: viewer123
INSERT INTO users (username, password_hash, role, full_name) VALUES
  ('admin',  '$2b$10$xoT7avxCF2MBn3H/M0JXoeidrvzhMnzYEtyz085VXlNmzUNYVj32C', 'ADMIN',  'Admin User'),
  ('viewer', '$2b$10$tWlsE0RakWspRle/WKixMuhBszleGiooB0.t1oVnrltbnII30lK1G', 'VIEWER', 'Viewer User');


-- =====================================================
-- Sequence: project_id_seq
-- Used to generate IDs like PRJ-0001, PRJ-0002 ...
-- =====================================================
CREATE SEQUENCE project_id_seq START 1;

-- =====================================================
-- Table: projects
-- Stores all project records with AI predictions
-- Column names match Java ProjectDAO exactly
-- =====================================================
CREATE TABLE projects (
    project_id            VARCHAR(20)    PRIMARY KEY,   -- e.g. PRJ-0001
    title                 VARCHAR(200)   NOT NULL,
    project_type          VARCHAR(100)   NOT NULL,
    deadline              INTEGER        NOT NULL,       -- deadline_days 1-5
    base_revenue          DECIMAL(12,2)  NOT NULL,

    -- AI-predicted fields (8 fields returned by Python)
    complexity_level      VARCHAR(50),
    client_priority       VARCHAR(50),
    team_experience_level VARCHAR(50),
    predicted_delay_rate  VARCHAR(20),
    predicted_completion_days DECIMAL(6,2),
    delay_days            VARCHAR(50),
    completed_on_time     VARCHAR(10),
    final_revenue_realized DECIMAL(12,2),
    is_emergency          BOOLEAN DEFAULT FALSE,

    -- Metadata
    created_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- Table: schedules
-- Stores each generated weekly schedule header
-- =====================================================
CREATE TABLE schedules (
    schedule_id   SERIAL         PRIMARY KEY,
    total_revenue DECIMAL(12,2),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- =====================================================
-- Table: schedule_entries
-- Stores which project is assigned to which day
-- =====================================================
CREATE TABLE schedule_entries (
    entry_id    SERIAL       PRIMARY KEY,
    schedule_id INTEGER      REFERENCES schedules(schedule_id) ON DELETE CASCADE,
    day_number  INTEGER      CHECK (day_number BETWEEN 1 AND 5),
    day_name    VARCHAR(10),
    project_id  VARCHAR(20)  REFERENCES projects(project_id) ON DELETE CASCADE,
    revenue     DECIMAL(12,2)
);

-- Create indexes for better performance
CREATE INDEX idx_projects_deadline  ON projects(deadline);
CREATE INDEX idx_projects_revenue   ON projects(final_revenue_realized DESC);
CREATE INDEX idx_schedule_entries_schedule ON schedule_entries(schedule_id);
CREATE INDEX idx_schedule_entries_project  ON schedule_entries(project_id);

-- View for easy schedule visualization
CREATE OR REPLACE VIEW v_latest_schedule AS
SELECT
    se.day_number,
    se.day_name,
    p.project_id,
    p.title,
    p.project_type,
    p.deadline,
    p.base_revenue,
    p.complexity_level,
    p.client_priority,
    p.final_revenue_realized
FROM schedule_entries se
JOIN schedules s  ON s.schedule_id = se.schedule_id
JOIN projects  p  ON p.project_id  = se.project_id
WHERE s.schedule_id = (SELECT MAX(schedule_id) FROM schedules)
ORDER BY se.day_number;

-- Success message
SELECT 'ProManage DB schema created successfully' as message;
