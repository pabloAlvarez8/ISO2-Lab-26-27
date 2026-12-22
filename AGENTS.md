# Project Instructions — AlohaRent (es.uclm.rental_platform)

## Communication & Output Rules
- Always reply in Spanish.
- Be strictly concise: give only the minimum context needed to understand the solution.
- No greetings, conversational filler, or closing summaries.
- Do not explain step-by-step unless the user explicitly asks for details.

## Tech Stack & Commands
- Stack: Java 21, Spring Boot 3.3.4, Spring MVC, Thymeleaf, Spring Data JPA, Spring Security, H2, JUnit 5.
- Always check `pom.xml` and `application.properties` before proposing config fixes.
- Always use Maven Wrapper (never global `mvn`):
  - Clean/Compile: `./mvnw clean test-compile`
  - Test all: `./mvnw test` | Single test: `./mvnw test -Dtest=Class#method`
  - Verify (DoD required): `./mvnw verify`
  - Run app: `./mvnw spring-boot:run` (http://localhost:8080/)
- GitHub CLI (Read-only):
  - Inspect issue: `gh issue view <number>`

## Architecture Rules (ADR-002)
- Base package: `es.uclm.rental_platform`
- Strict layered packages: `domain`, `repository`, `service`, `web` (Controller -> Service -> Repository -> Persistence).
- Zero business logic in `@Controller` (`web` layer).
- Dependency Injection: Constructor injection only (never `@Autowired` on fields).
- Views: Server-side rendered HTML in `src/main/resources/templates/` using Thymeleaf.
- JPA Portability (DB-agnostic):
  - Default `@ManyToOne` / `@OneToMany` to `FetchType.LAZY`.
  - Put `@Transactional` on `@Service`, never on `@Controller`.
  - Escape SQL reserved words in `@Table` (`users`, `orders`, `bookings`).

## Mandatory Development Process (ISO2 Lab)
Before implementing a task:
1. Read the related issue and its acceptance criteria.
2. Inspect the relevant repository files.
3. Propose an implementation plan.
4. Identify affected components and possible risks.
5. Do not make changes until the plan has been reviewed.

After implementation:
1. Build and verify the project (`./mvnw verify`).
2. Execute the relevant tests.
3. Explain the changes performed concisely.
4. Report any unresolved problem or assumption for `AI_USAGE.md`.

## Restrictions
- Do not invent requirements or silently change architecture.
- Do NOT write unit/slice test implementations unless explicitly requested by the user (only create empty test class skeletons if needed).
- Do not remove existing tests to make the build pass.
- Do not integrate or approve changes.
- NEVER run `git commit`, `git push`, `git merge`, or create/merge/approve Pull Requests (`gh pr`). All Git write operations are strictly human-only.

### Skill: Review JUnit tests

Use this skill when implementing or reviewing automated JUnit tests.

1. Read the related issue, acceptance criteria, and relevant entries in `TEST_PLAN.md`.
2. Inspect the production code and the affected test classes.
3. Check that each test protects a clear behavior or acceptance criterion and uses appropriate valid, invalid, or boundary data.
4. Verify that assertions check meaningful outcomes (not trivially always true) and that test names clearly describe the behavior under test.
5. Check that the test scope is appropriate and avoids unnecessary coupling to internal implementation details.
6. Run the relevant Maven test or verification command.
7. Summarize what behavior is protected, any weak, fragile, or missing tests, and any assumptions or open questions.

Do not:
- Remove or disable tests to make the build pass.
- Weaken assertions just to get a green test result.
- Change production code or requirements solely to fit a test.
- Hide failing tests or Maven verification errors.
- Add unrelated functionality or approve/integrate changes automatically without human review.

### Skill: Software verification
Use when reviewing tests, Maven, Surefire or JaCoCo.
1. Read issue and `docs/testing/TEST_PLAN.md`.
2. Inspect existing tests.
3. Interpret `test`/`verify` and reports.
4. Relate coverage to requirements.
5. Propose changes before editing.
6. Wait for human approval.
Never delete tests, weaken asserts or chase coverage only.

### Skill: Software quality analysis
Use when reviewing SonarQube results, quality issues or technical debt.
1. Read `docs/quality/QUALITY_PLAN.md`.
2. Inspect issue, rule and affected code.
3. Explain why the issue appears.
4. Evaluate its real impact.
5. Relate it to quality objectives and debt.
6. Propose alternative treatments.
7. Identify risks and regression tests.
8. Recommend an action.
9. Wait for human approval.
