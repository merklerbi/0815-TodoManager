
# AGENTS.md

## Project

Name: 0815-TodoManager

A minimalistic, professionally engineered, server-rendered
Todo management web application.

Prioritize excellent UI/UX, maintainability, simplicity,
correctness and reproducible builds.

## Functional requirements

- Create, rename and delete todo lists.
- Create, edit and delete todo items within lists.
- Mark todo items as completed or open.
- Filter items by all, open or completed.
- Display completion progress for each list.
- Provide useful empty, error and success states.
- Require confirmation before destructive actions.
- All application data is stored in memory.
- Data loss on application restart is intentional.

## Non-goals

- No database or persistent application data.
- No authentication or authorization.
- No user management.
- No separate REST API.
- No SPA framework.
- No frontend build pipeline.
- No microservices.
- No cloud infrastructure.
- No Kubernetes.
- No speculative abstractions.
- No additional business features.

## Technology stack

- Java 25 LTS, Eclipse Temurin.
- Spring Boot 4.2.x, stable releases only.
- Spring MVC.
- Thymeleaf.
- Jakarta Bean Validation.
- HTML5 and modern CSS.
- Vanilla JavaScript and HTMX.
- Lucide icons.
- Gradle 9.9.3 with Kotlin DSL and Gradle Wrapper.
- JUnit, AssertJ and Spring MockMvc.
- Spotless with a Java 25 compatible formatter.
- Docker and Docker Compose.
- GitHub Actions and GitHub Container Registry.
- Mise for local development tools.

Use explicitly pinned, compatible dependency versions.
Do not introduce unnecessary dependencies.

## Architecture

Use a pragmatic DDD-inspired layered architecture
within a single Gradle module.

Base package: dev.reddog.todomanager

Organize code into:

- domain
- application
- infrastructure
- presentation

Domain:
- TodoList aggregate root.
- TodoItem entity.
- Domain invariants and business behavior.
- Repository interface.
- No Spring or infrastructure dependencies.

Application:
- Application services implementing use cases.
- Coordinate domain operations and repositories.

Infrastructure:
- Thread-safe in-memory repository implementation.
- Technical configuration where necessary.

Presentation:
- Spring MVC controllers.
- Form objects and validation.
- View models.
- Thymeleaf templates and fragments.

Keep controllers thin.
Use constructor injection.
Use UUIDs for entity identifiers.
Do not expose mutable internal collections.
Protect concurrent read-modify-write operations.

Avoid CQRS, domain events, generic repositories,
unnecessary interfaces and excessive layering.

## UI/UX

Create a polished, minimal, contemporary productivity app.

- Responsive desktop and mobile layouts.
- Desktop sidebar for todo lists.
- Focused main content area for todo items.
- Clear typography and visual hierarchy.
- Consistent spacing and component design.
- CSS custom properties as design tokens.
- Light and dark themes.
- Respect system color scheme by default.
- Persist theme preference locally.
- Accessible forms and controls.
- Visible keyboard focus.
- WCAG 2.2 AA as accessibility target.
- Respect prefers-reduced-motion.
- Subtle, purposeful animations.
- Use HTMX for focused partial page updates.
- Core CRUD functionality must work without JavaScript.
- Serve static assets locally.
- No runtime CDN dependencies.
- No generic Bootstrap-style appearance.

Application language: English.
Code and technical documentation: English.

## Security

Treat all user input as untrusted.
Validate input on the server.
Escape user-generated content.
Never use GET requests for mutations.
Protect state-changing browser requests against
cross-site request forgery without adding login flows.

Bind local execution to 127.0.0.1 by default.
Allow container execution on 0.0.0.0.
Publish container ports to localhost only by default.

Do not expose this unauthenticated application
to the public internet.

## Testing

Write meaningful, deterministic tests.

Cover:
- Domain invariants and state transitions.
- Core application use cases.
- In-memory repository behavior.
- MVC request handling and validation.
- Missing resources.
- At least one complete CRUD integration scenario.

Do not mock simple domain objects.
Do not weaken tests to hide implementation defects.

## Build and delivery

- Commit the complete Gradle Wrapper.
- Configure the Java 25 toolchain.
- Configure Spotless.
- Ensure ./gradlew check includes formatting checks.
- Provide an executable Spring Boot JAR.
- Provide a multi-stage Dockerfile.
- Run the container as a non-root user.
- Provide compose.yaml and .dockerignore.
- Provide a minimal health endpoint.
- Provide GitHub Actions CI for pushes and pull requests.
- Build and smoke-test the container.
- Publish images to GHCR only from trusted main
  branch or release tag workflows.
- Use least-privilege workflow permissions.
- Pin GitHub Actions to verified commit SHAs.

## Development workflow

Use mise exec -- for Java and Gradle commands
when required by the local shell environment.

After implementing a task:
1. Run relevant formatting checks.
2. Run relevant tests.
3. Build the application.
4. Inspect the result.
5. Fix discovered defects.
6. Rerun verification.

Inspect actual command output.
Never claim that unexecuted tests passed.

Make reasonable local implementation decisions
without requesting confirmation for routine actions.

Keep changes focused on the current task.
Do not implement features outside the agreed scope.

Do not run sudo, modify host system configuration,
access unrelated personal files, expose secrets,
delete unrelated files, push commits or publish
artifacts without explicit user authorization.

Ask before escalating beyond the workspace sandbox.
Docker host access requires explicit authorization.

Do not create Git commits automatically.
The user owns Git checkpoints.

Report completed work, verification results,
remaining problems and significant decisions.

## Definition of done

- Requirements implemented.
- Application starts successfully.
- Formatting checks pass.
- Tests pass.
- Build succeeds.
- Docker and Compose execution verified.
- UI inspected at desktop and mobile sizes.
- README contains reproducible instructions.
- No unnecessary complexity or known critical defects.
