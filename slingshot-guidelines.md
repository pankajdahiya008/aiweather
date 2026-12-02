# Slingshot Coding Guidelines

## Project context

This repository is a full-stack weather prediction application:

- **Backend:** Java 21, Spring Boot 3.4, Maven, JUnit 5, Mockito.
- **Frontend:** React 18, Vite 5, JavaScript, CSS.
- **Runtime constraint:** Node.js 18.20.8 is supported; keep Vite pinned to the Node 18-compatible 5.4.x line.

## General standards

1. Prefer small, single-responsibility classes, functions, and React components.
2. Use descriptive names and preserve the existing package and folder structure.
3. Validate external input at the boundary and return actionable, safe error messages.
4. Never commit API keys, tokens, credentials, or local machine paths.
5. Keep network timeouts, provider URLs, and ports configurable through environment variables or application configuration.
6. Preserve accessibility: semantic HTML, associated labels, keyboard support, visible focus, and clear status/error messaging.
7. Avoid unnecessary dependencies; use the existing Maven and npm setup unless there is a clear maintenance benefit.
8. Add or update tests for behavior changes. Include a happy path and at least one failure or edge case.
9. Keep provider-specific response parsing isolated from controller and UI concerns.
10. Prefer immutable data and explicit types on the Java side; avoid unchecked casts.

## Backend guidelines

- Use constructor injection.
- Keep controllers thin and delegate business logic to services.
- Use `ResponseEntity` or typed response DTOs for stable API contracts.
- Handle provider failures, malformed JSON, empty results, timeouts, and invalid locations explicitly.
- With Mockito `HttpClient` tests, use an explicit `<String>` type witness and create response fixtures before `when(...).thenReturn(...)` to avoid generic inference and unfinished-stubbing failures.
- Run `mvn test` before considering a backend change complete.

## Frontend guidelines

- Keep data fetching and view rendering understandable and testable.
- Represent loading, success, empty, and error states explicitly.
- Keep user-facing text concise and useful; do not expose provider internals.
- Use the existing React/Vite versions unless Node support is intentionally upgraded.
- Run `npm run build` from `frontend` before considering a frontend change complete.

## Change workflow

1. Inspect the relevant files and existing tests.
2. State the input, output, error states, and success criteria.
3. Make the smallest maintainable change.
4. Add or update focused tests.
5. Run backend tests, frontend build, and a smoke test when applicable.
6. Review the diff for security, accessibility, performance, and accidental secrets.
7. Summarize changed files and verification results.
