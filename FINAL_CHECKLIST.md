# Final Checklist (Phase 7.5)

This checklist helps confirm the project is complete, secure, testable, and documented.

## Build & test

- [x] `./mvnw clean test` passes (PowerShell: `.\mvnw.cmd clean test`)
- [x] JaCoCo report generates successfully
  - HTML: `target/site/jacoco/index.html`
  - XML: `target/site/jacoco/jacoco.xml`

## Security

- [x] JWT access + refresh tokens implemented
- [x] Stateless Spring Security configuration
- [x] Custom 401 (`JwtAuthenticationEntryPoint`) and 403 (`CustomAccessDeniedHandler`)
- [x] Method-level authorization via `@PreAuthorize` where needed
- [x] Refresh tokens cannot be used as access tokens

## API features

- [x] REST controllers implemented for auth, tasks, projects, comments, users, and admin task/project restore
- [x] Pagination & sorting utilities and paginated responses
- [x] Search endpoints (tasks/users as implemented)
- [x] CSV export for project tasks

## Data & domain behavior

- [x] JPA repositories with custom queries for filtering/search/access
- [x] Soft delete for tasks and projects (hidden by default via SQL restriction)
- [x] Admin restore for soft-deleted tasks and projects

## Optional capabilities (implemented as stubs/feature flags)

- [x] Email service abstraction with logging implementation
- [x] Scheduled jobs (reminder/cleanup) wired and controllable via properties

## Testing

- [x] Service unit tests (Auth/Task/Project/User)
- [x] Controller tests with `@WebMvcTest` + Spring Security test support
- [x] Repository tests with `@DataJpaTest`
- [x] Test configuration disables schedulers

## Documentation

- [x] `README.md` covers setup, run, auth flow, endpoint overview, and troubleshooting
- [x] Sample dev data available (`data.sql`) and sequence alignment handled for H2

