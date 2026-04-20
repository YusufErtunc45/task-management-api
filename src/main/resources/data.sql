-- Sample data for development (H2). Loaded after Hibernate DDL when using profile `dev`.
-- Password for every seeded user is: password
-- BCrypt ($2a$10$...) verified with Spring Security-compatible hashes.

INSERT INTO users (id, username, email, password, first_name, last_name, role, is_active, created_at, updated_at) VALUES
(1, 'admin', 'admin@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'System', 'Admin', 'ADMIN', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'jdoe', 'john.doe@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'John', 'Doe', 'USER', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 'msmith', 'mary.smith@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Mary', 'Smith', 'USER', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(4, 'alee', 'alex.lee@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Alex', 'Lee', 'USER', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(5, 'sprakash', 'priya.r@example.com', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Priya', 'R', 'USER', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO projects (id, name, description, owner_id, is_active, deleted, deleted_at, created_at, updated_at) VALUES
(1, 'Platform Core', 'Core APIs, auth, and shared libraries for all products.', 1, true, false, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'Mobile App Revamp', 'Customer-facing mobile experience redesign.', 2, true, false, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 'Data Analytics', 'Warehouse pipelines and reporting dashboards.', 1, true, false, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO project_members (project_id, user_id) VALUES
(1, 2), (1, 3),
(2, 1), (2, 4),
(3, 2), (3, 5);

INSERT INTO tasks (id, title, description, status, priority, project_id, assigned_to_id, creator_id, due_date, created_at, updated_at, deleted, deleted_at) VALUES
(1, 'Design auth flow', 'Sequence diagrams and token lifetimes.', 'TODO', 'HIGH', 1, 2, 1, TIMESTAMP '2026-04-10 17:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(2, 'Implement JWT filter', 'Wire OncePerRequestFilter; add tests in Phase 7.', 'IN_PROGRESS', 'CRITICAL', 1, 2, 1, TIMESTAMP '2026-04-05 12:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(3, 'Harden CORS', 'Whitelist known front-end origins only.', 'IN_REVIEW', 'MEDIUM', 1, 3, 1, TIMESTAMP '2026-04-02 09:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(4, 'Document security headers', 'README + Swagger security schemes.', 'DONE', 'LOW', 1, 4, 1, TIMESTAMP '2026-03-20 18:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(5, 'Rotate dev secrets', 'Move secrets to env vars for prod profile.', 'TODO', 'MEDIUM', 1, 1, 1, TIMESTAMP '2026-04-15 10:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(6, 'UI kit migration', 'Replace legacy components with design system.', 'IN_PROGRESS', 'HIGH', 2, 2, 2, TIMESTAMP '2026-04-08 14:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(7, 'Offline mode spike', 'Prototype local cache sync strategy.', 'TODO', 'CRITICAL', 2, 4, 2, TIMESTAMP '2026-04-12 11:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(8, 'Push notification audit', 'List all push paths; reduce noise.', 'IN_REVIEW', 'MEDIUM', 2, 5, 2, TIMESTAMP '2026-03-28 16:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(9, 'App store screenshots', 'Localized assets for v2 launch.', 'TODO', 'LOW', 2, 3, 2, TIMESTAMP '2026-04-20 09:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(10, 'Beta signup fixes', 'Validate email domain allow-list.', 'DONE', 'HIGH', 2, 2, 2, TIMESTAMP '2026-03-25 13:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(11, 'Ingest nightly sales', 'Schedule batch from S3 landing zone.', 'TODO', 'CRITICAL', 3, 1, 1, TIMESTAMP '2026-04-01 08:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(12, 'Define executive dashboard KPIs', 'Revenue, churn, and funnel charts.', 'IN_PROGRESS', 'HIGH', 3, 5, 1, TIMESTAMP '2026-04-09 15:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(13, 'Data quality checks', 'Great Expectations / dbt tests for core tables.', 'IN_REVIEW', 'MEDIUM', 3, 3, 1, TIMESTAMP '2026-04-04 10:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(14, 'Archive cold partitions', 'TTL policy for raw events older than 18 months.', 'TODO', 'LOW', 3, 4, 1, TIMESTAMP '2026-05-01 00:00:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL),
(15, 'Document lineage', 'OpenLineage export for top 5 pipelines.', 'DONE', 'MEDIUM', 3, 2, 1, TIMESTAMP '2026-03-22 17:30:00', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false, NULL);

INSERT INTO task_tags (task_id, tag) VALUES
(1, 'security'), (1, 'design'),
(2, 'security'), (2, 'backend'),
(6, 'mobile'), (6, 'ux'),
(11, 'data'), (11, 'etl'),
(15, 'docs'), (15, 'compliance');

INSERT INTO task_comments (id, content, task_id, author_id, likes, created_at, updated_at) VALUES
(1, 'Please align with OAuth2 recommendation from the course materials.', 1, 3, 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(2, 'Filter ordering should run before controller advice — noted for Phase 5.', 2, 1, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
(3, 'Lineage doc looks good for auditors; add owner on each dataset.', 15, 5, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- After explicit IDs in INSERTs, advance H2 IDENTITY so new rows (e.g. registration) do not collide.
ALTER TABLE users ALTER COLUMN id RESTART WITH 6;
ALTER TABLE projects ALTER COLUMN id RESTART WITH 4;
ALTER TABLE tasks ALTER COLUMN id RESTART WITH 16;
ALTER TABLE task_comments ALTER COLUMN id RESTART WITH 4;
