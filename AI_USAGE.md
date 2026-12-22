# AI Usage Log (Registro de uso de IA)

This document records all relevant Artificial Intelligence (AI) interventions performed during the development of the **AlohaRent** project, ensuring full traceability, human oversight, and engineering rigor.

## Core Principles

- **Human Decision Authority:** AI may propose solutions, but the engineering team makes the final decision.
- **Full Comprehension & Review:** Every code or configuration change must be thoroughly understood and reviewed by a team member before adoption.
- **Automated & Tool Verification:** All AI proposals must be verified using the project's official toolchain (`./mvnw test`, `./mvnw verify`, static analysis).
- **Mandatory Human Gatekeeping:** No AI-generated code or artifact shall be integrated into `develop` or `main` without prior human review via Pull Request.
- **Strict Version Control:** AI agents are strictly forbidden from executing Git write operations (`commit`, `push`, `merge`, or `pr`).

## Logging Template (Standard Entry Format)

For each relevant AI-assisted task, record:
- **Date & Milestone:** `YYYY-MM-DD` | Milestone (`Hito 1`, `Hito 2`, `Hito 3`)
- **Task / Issue:** Related GitHub Issue or branch name
- **AI Agent / Model Used:** Tool and model (e.g., Antigravity, Gemini CLI, Claude)
- **AI Proposal Summary:** What the agent generated or analyzed
- **Human Review & Adjustments:** What the team modified, rejected, or refined
- **Verification Executed:** Commands run to validate the output

---

## Milestone 1 - Functional Development (Hito 1 - Desarrollo funcional)

### Entry 1.1 — AI Agentic Architecture & Context Setup (v1.0.0)
- **Date:** 2026-10-19
- **Branch / Task:** `chore/ai-agents-setup` — Configure repository context files (`AGENTS.md`, `GEMINI.md`, `CLAUDE.md`), modular skills (`SKILL.md`), and read-only sub-agents.
- **AI Proposal Summary:** Initial boilerplate for context rules, vertical-slice skills, and JPA/domain reviewers.
- **Human Review & Adjustments:**
  - Removed model-specific role restrictions from root files so any active model operates full-stack without artificial limitations.
  - Made JPA rules database-agnostic (decoupled from H2-specific constraints) to support future DB engine migrations.
  - Configured testing policy so agents do not write unrequested tests during feature implementation, while strictly auditing tests once written.
  - Added strict prohibition against AI-executed Git commits, pushes, or Pull Requests.
- **Verification Executed:** Manual inspection of `git diff`, directory structure validation, and `./mvnw test-compile`.

### Entry 1.2 — Login & Registration Integration with H2 Persistence & AlohaRent UI (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Integration of stash UI (Airbnb-style AlohaRent views, global persistent search bar, login and registration templates) with backend persistence in H2, BCrypt password hashing, and test suite.
- **AI Proposal Summary:** Resolved merge conflict in `home.html`, updated `fragments/header.html` with dynamic session management, integrated error/success feedback and role selection into `login.html` and `register.html`, added transactionality and validation to `UserService`, and created unit/slice tests for service and web controllers.
- **Human Review & Adjustments:** Implementation plan reviewed and approved before applying changes; Git write commands restricted to human-only.
- **Verification Executed:** `.\mvnw.cmd test` and `.\mvnw.cmd verify` passing 100% (17/17 tests passing).

### Entry 1.3 — Auto-login upon Registration, Dedicated Dashboard & Profile View (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Implement auto-login on registration, dedicated user dashboard/profile view with guest protection, and domain exceptions.
- **AI Proposal Summary:** Created `dashboard.html` with dual view states (restricted view for anonymous users showing only Login/Register/Home options, and full profile view for authenticated users with Home/Profile/Logout actions), enabled auto-login in `AuthController.processRegister`, introduced `UserAlreadyExistsException` and `InvalidCredentialsException`, and expanded test suite to 21 tests.
- **Human Review & Adjustments:** Plan approved before changes; user specified exact options for anonymous visitors to dashboard.
- **Verification Executed:** `.\mvnw.cmd test` and `.\mvnw.cmd verify` passing 100% (21/21 tests passing).

### Entry 1.4 — View Separation: Streamlined Dashboard & Dedicated Profile (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Separate `/dashboard` (focused actions) and `/profile` (account details without redundant self-links).
- **AI Proposal Summary:** Created `profile.html` rendering account details from database without redundant "Ver perfil" button; simplified `dashboard.html` to exclusively offer the 3 requested actions (Ver perfil, Volver a inicio, Cerrar sesión); updated `AuthController.showProfile` to render `profile.html` with guest protection, and updated web slice tests.
- **Human Review & Adjustments:** Plan approved before execution.
- **Verification Executed:** `.\mvnw.cmd test` and `.\mvnw.cmd verify` passing 100% (21/21 tests passing).
### Entry 1.5 — Post-Registration Landing Dashboard Isolation & Profile Actions Refinement (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Isolate post-registration dashboard landing page, ensuring the dashboard appears only after registration, and removing panel navigation from the profile page.
- **AI Proposal Summary:** Removed "Volver al panel" button from `profile.html` so dashboard is only visited immediately following registration; updated `fragments/header.html` to link directly to `/profile`; and updated assertions in `WebControllersTest.java` to verify profile contains only home/logout actions.
- **Human Review & Adjustments:** Plan approved before execution.
- **Verification Executed:** `./mvnw verify` passing 100% (21/21 tests passing).

### Entry 1.6 — Modularization of Reusable Thymeleaf Fragments & Welcome Banner Refinement (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Modularize reusable UI fragments into dedicated folders (`fragments/layout/`, `fragments/components/`) and refine session welcome banner.
- **AI Proposal Summary:** Extracted monolithic `fragments/header.html` into `fragments/layout/head.html`, `fragments/layout/header.html`, and `fragments/layout/footer.html`; created `fragments/components/banner.html` and `alerts.html`; migrated all view templates (`home.html`, `login.html`, `register.html`, `dashboard.html`, `profile.html`); removed logout action from the top welcome banner and added an interactive dismiss ("X") button.
- **Human Review & Adjustments:** Implementation plan submitted and approved; user confirmed requirement to remove logout option from banner and add dismissal button; backward-compatibility preserved.
- **Verification Executed:** `./mvnw test` and `./mvnw verify` passing 100% (21/21 tests passing).

### Entry 1.7 — Registration Input Validation, Home Empty State & Robust Verification Suite (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Implement strict input validation for user registration (minimum 8 characters for password and RFC-compliant email regex), replace fake accommodations with empty state in `home.html`, and implement comprehensive boundary and negative test suites.
- **AI Proposal Summary:** Created `InvalidRegistrationDataException`; enhanced `UserService.registerUser` with email format checking (`EMAIL_PATTERN`) and 8-character password length constraint; removed mockup accommodation cards and filter bar from `home.html` in favor of a clean empty state; created parametrized and boundary tests in `UserServiceTest.java` (testing boundary 7 vs 8 chars, email format variants, null/blank inputs) and web slice tests in `WebControllersTest.java` checking persistence guarantees and error views.
- **Human Review & Adjustments:** Plan reviewed and approved; user instructed to create rigorous tests verifying consistent business logic rather than trivial tests.
- **Verification Executed:** `./mvnw test` and `./mvnw verify` passing 100% (32/32 tests passing).
### Entry 1.8 — Test Suite Reorganization by Architectural Layer (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Reorganize login and registration test suites according to component responsibilities (persistence/repository, business logic/service, HTTP/controllers).
- **AI Proposal Summary:** Created `UserRepositoryTest` (`@DataJpaTest`) in `es.uclm.rental_platform.persistence` to test persistence, queries (`findByEmail`, `existsByEmail`), and unique email database constraint (`DataIntegrityViolationException`); isolated unit tests in `UserServiceTest` for business validation and authentication; verified `WebControllersTest` for HTTP flow, sessions, redirects, and views. Total tests: 38.
- **Human Review & Adjustments:** Implementation plan submitted and approved; no unnecessary security test class added as authentication is handled without custom security filter chains.
- **Verification Executed:** `./mvnw test` and `./mvnw verify` passing 100% (38/38 tests passing).

### Entry 1.9 — Spring Security Integration & Component-Specific Test Suite Modularization (feat/17-login-registro)
- **Date:** 2026-10-19
- **Branch / Task:** `feat/17-login-registro` — Implement Spring Security configuration (`SecurityConfig`), configure active CSRF protection, synchronize `SecurityContext` in `AuthController`, and modularize tests into component-focused suites (`AuthControllerTest`, `HomeControllerTest`, `SecurityConfigTest`, `UserServiceTest`, `UserRepositoryTest`).
- **AI Proposal Summary:** Added `spring-boot-starter-security` and `spring-security-test` to `pom.xml`; created `SecurityConfig.java` configuring public endpoints, protected `/profile`, `LoginUrlAuthenticationEntryPoint`, active CSRF protection (ignoring only H2 console), and `PasswordEncoder` bean; injected `PasswordEncoder` in `UserService`; synchronized `SecurityContext` in `AuthController`; divided monolithic controller tests into `AuthControllerTest` and `HomeControllerTest`; added `SecurityConfigTest` verifying public/protected access rules and CSRF rejection on missing tokens; removed obsolete `WebControllersTest`. Total tests: 44.
- **Human Review & Adjustments:** User requested to mitigate risks logically and securely (enabling active CSRF protection rather than disabling it, using `.with(csrf())` in tests, and integrating Spring Security authentication).
- **Verification Executed:** `./mvnw test` and `./mvnw verify` passing 100% (44/44 tests passing).

### Entry 1.10 — Accommodation Booking Slice with Date Overlap Validation & Full Layer Testing (feat/31-booking-reservation)
- **Date:** 2026-10-20
- **Branch / Task:** `feat/31-booking-reservation` — Implement accommodation booking vertical slice (Issue #31) encompassing JPA domain modeling, date overlap query prevention, business logic invariants, Thymeleaf booking views, and full test suite.
- **AI Proposal Summary:** Proposed and implemented `Booking` entity and `BookingStatus` enum; created `BookingRepository` with JPQL query detecting date overlap intervals (`checkIn < :checkOut AND checkOut > :checkIn`); developed `BookingService` with invariants (capacity constraints, future date checks, price calculation based on total nights); built `BookingController` and Thymeleaf views (`booking/book-property.html` and `booking/my-bookings.html`) with CSRF protection and alert feedback; and implemented 23 new tests across persistence (`BookingRepositoryTest`), service (`BookingServiceTest`), and web controller (`BookingControllerTest`). Total test suite expanded to 67 tests.
- **Human Review & Adjustments:** Human developer reviewed and approved the implementation plan prior to modification; confirmed incremental multi-commit roadmap for traceability; verified edge cases such that matching check-out and check-in days do not trigger false positive overlaps.
- **Verification Executed:** `.\mvnw.cmd test` and `.\mvnw.cmd verify` passing 100% (67/67 tests passing).

### Entry 1.11 — Resolution of Merge Conflicts across Property Domain, Persistence, Service, and Web Controllers (chore/pr-35-conflict-fix)
- **Date:** 2026-10-20
- **Branch / Task:** `chore/pr-35-conflict-fix` — Resolve merge conflicts between branch `origin/develop` (PR #34, Issues #23 and #31) and PR #35 (Search vertical slice and reactive UI filters), unifying the `Property` domain entity, repository query mechanisms, service validation/search logic, and home web controller without dropping any functionality.
- **AI Proposal Summary:** Proposed and implemented unified `Property.java` combining UML domain fields (`address`, `destination`, `type`, `directBooking`) and extended search fields (`title`, `city`, `propertyType`, `available`, `rating`, `reviewCount`) with bidirectional defensive synchronization in constructors and setters; merged `PropertyRepository` providing `existsByAddress`, `findByAvailableTrue`, and multi-criteria JPQL query with `COALESCE` handling; combined `PropertyService` with transactional property registration, defensive field syncing, and multi-parameter search; updated `HomeController` to provide both `"inmuebles"` and `"properties"` to the view model; and documented risks R-03, R-04, and R-05 with technical mitigations in `docs/risks/README.md`.
- **Human Review & Adjustments:** Human developer reviewed and approved the implementation plan prior to modification, requesting explicit documentation and resolution of risks in `docs/risks/README.md`.
- **Verification Executed:** Executed `.\mvnw.cmd clean test-compile`, `.\mvnw.cmd test`, and `.\mvnw.cmd verify` (DoD required) with 100% passing rate (67/67 tests passing, `BUILD SUCCESS`).

### Entry 1.12 — Review and Rating System, Generic H2 Dataset, and Scrollable Reviews View (chore/pr-35-conflict-fix)
- **Date:** 2026-10-21
- **Branch / Task:** `chore/pr-35-conflict-fix` — Implement a functional star rating and review subsystem (ratings 0.5 to 5.0 in increments of 0.5 with text comments), atomic recalculation of property rating/reviewCount, generic dataset in `data.sql`, and a dedicated scrollable reviews section with review counter on the accommodation page.
- **AI Proposal Summary:** Created `Review.java` entity in `domain` and `ReviewRepository` in `repository`; developed `ReviewService` with input validation (0.5 to 5.0 range and half-star multiples), text length constraints, and atomic recalculation/persistence of `Property.rating` and `Property.reviewCount`; added endpoints `GET /properties/{propertyId}` and `POST /properties/{propertyId}/reviews` in `PropertyController`; created `fragments/components/reviews.html` reusable fragment featuring review counter, vertical scrollable container (`max-h-96 overflow-y-auto`), and interactive star rating form; created `property-detail.html` and updated `book-property.html`, `search.html` and `home.html` with direct navigation links; added `src/main/resources/data.sql` with representative accommodation catalog and genuine reviews, configuring `spring.jpa.defer-datasource-initialization=true`; isolated the test environment with `src/test/resources/application.properties` (`spring.sql.init.mode=never`); and documented risks R-06, R-07, and R-08 in `docs/risks/README.md`.
- **Human Review & Adjustments:** Human developer reviewed and approved the implementation plan prior to modification, instructing to document and mitigate risks under `docs/risks/` and adhere strictly to project rules.
- **Verification Executed:** Executed `.\mvnw.cmd clean test-compile`, `.\mvnw.cmd test` (67/67 tests passing), and `.\mvnw.cmd verify` (DoD required) with `BUILD SUCCESS`.

### Entry 1.13 — Interactive Half-Star Rating Selector Component (chore/pr-35-conflict-fix)
- **Date:** 2026-10-21
- **Branch / Task:** `chore/pr-35-conflict-fix` — Replace the dropdown menu rating selector with an interactive 5-star visual component that dynamically fills half-by-half (0.5 to 5.0) upon mouse hover and click.
- **AI Proposal Summary:** Updated `fragments/components/reviews.html` to integrate SVG-based star containers with dual half-targets (`data-rating` from 0.5 to 5.0 in 0.5 increments), dynamic clip-filling amber layers, live text badges, and synchronization into `<input type="hidden" name="rating">`; documented risk R-09 in `docs/risks/README.md`.
- **Human Review & Adjustments:** Human developer reviewed and approved the implementation plan prior to modification, requesting to mitigate risks and proceed without altering any other components.
- **Verification Executed:** Executed `.\mvnw.cmd clean test-compile`, `.\mvnw.cmd test` (67/67 tests passing), and `.\mvnw.cmd verify` (DoD required) with `BUILD SUCCESS`.
### Entry 1.14 — Home Page Property Card Image Banner Integration (feat/22-valoraciones)
- **Date:** 2026-10-21
- **Branch / Task:** `feat/22-valoraciones` — Add property image banners to accommodation cards on the home page (`home.html`) with fallback image support and link navigation.
- **AI Proposal Summary:** Updated `home.html` to include a header image container (`relative h-48 overflow-hidden bg-slate-100`) for each property card, evaluating `prop.imageUrl` with a high-resolution Unsplash fallback, repositioning the accommodation type badge over the image, and wrapping the image in an anchor linking to `/properties/{id}`; documented risk R-10 in `docs/risks/README.md`.
- **Human Review & Adjustments:** Human developer reviewed and approved the implementation plan prior to modification.
- **Verification Executed:** Executed `.\mvnw.cmd test` (67/67 tests passing) and `.\mvnw.cmd verify` (DoD required) with `BUILD SUCCESS`.

### Entry 1.15 — Search Date Overlap Filtering (fix/44-search-booking-overlap)
- **Date:** 2026-11-30
- **Branch / Task:** `fix/44-search-booking-overlap` — Issue #44: Exclude properties with overlapping `CONFIRMED` bookings during date-range search.
- **AI Proposal Summary:** Proposed and implemented a JPQL `NOT EXISTS` subquery in `PropertyRepository.searchProperties` checking `Booking` intervals (`checkIn < :checkout AND checkOut > :checkin`) when both dates are provided, and updated `PropertyService.search` to pass `checkin`, `checkout`, and `BookingStatus.CONFIRMED`.
- **Human Review & Adjustments:** Implementation plan and affected layers reviewed and approved before modifying files; verified that searches without a full date range preserve existing behavior.
- **Verification Executed:** `.\mvnw.cmd clean verify` passing 100% (67/67 tests, `BUILD SUCCESS`).

### Entry 1.16 — BookingService Transactional Self-Invocation & Booking Lazy Fetch (refactor/45-booking-transactional-lazy)
- **Date:** 2026-11-30
- **Branch / Task:** `refactor/45-booking-transactional-lazy` — Issue #45: Resolve Sonar `java:S6809` in `BookingService` and enforce `FetchType.LAZY` on `Booking` associations.
- **AI Proposal Summary:** Proposed switching `Booking.property` and `Booking.tenant` to `FetchType.LAZY`, adding `@EntityGraph(attributePaths = {"property", "tenant"})` to `BookingRepository` queries to prevent `LazyInitializationException`, and extracting a private `findBookingOrThrow` helper in `BookingService` to eliminate internal `@Transactional` self-invocation.
- **Human Review & Adjustments:** Scope and lazy-loading risk mitigation (`@EntityGraph`) reviewed and approved before applying changes.
- **Verification Executed:** `.\mvnw.cmd clean verify` passing 100% (67/67 tests, `BUILD SUCCESS`).

### Entry 1.17 — Wishlist / Favorites Vertical Slice (feat/wishlist-favorites)
- **Date:** 2026-12-01
- **Branch / Task:** `feat/wishlist-favorites` — Implement user wishlist/favorites vertical slice across domain, repository, service, web controller, Thymeleaf views, and tests.
- **AI Proposal Summary:** Proposed and implemented `WishlistItem` entity (`wishlist_items` table with unique constraint `(user_id, property_id)` and `FetchType.LAZY` associations), `WishlistRepository` (`@EntityGraph`), `WishlistService` (add, remove, toggle, query, count), `WishlistController` (`/favoritos`, `/favoritos/{propertyId}/toggle`, `/favoritos/{propertyId}/eliminar`), `PropertyController` `inWishlist` attribute, Thymeleaf views (`wishlist/my-wishlist.html`, `property-detail.html`, `header.html`), and 23 new unit/slice tests (`WishlistRepositoryTest`, `WishlistServiceTest`, `WishlistControllerTest`).
- **Human Review & Adjustments:** Team approved the 4-commit incremental delivery plan on an independent branch from `main`, kept CSRF protection and safe internal redirect validation in `WishlistController`, and added `mock-maker-subclass` in `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker` for JDK 25 compatibility.
- **Verification Executed:** `.\mvnw.cmd clean verify` passing 100% (90/90 tests, `BUILD SUCCESS`).

---

## Milestone 2 - Testing & Verification (Hito 2 - Pruebas y verificación)

### Entry 2.1 — JaCoCo Setup, Property/Review/Search Test Suites & TEST_PLAN (test/property-review-jacoco)
- **Date:** 2026-12-01
- **Branch / Task:** `test/property-review-jacoco` — Configure JaCoCo (`0.8.14`), implement unit/slice tests for Property, Review, and Search (`PropertyRepositoryTest`, `ReviewRepositoryTest`, `PropertyServiceTest`, `ReviewServiceTest`, `PropertyControllerTest`, and `HomeControllerTest` search cases), document `docs/testing/TEST_PLAN.md`, and add S7 verification skill to `AGENTS.md`.
- **AI Proposal Summary:** Proposed incremental 5-step plan adding `jacoco-maven-plugin`, 48 new JUnit 5/Mockito/MockMvc/DataJpaTest tests across repository/service/web layers, `TEST_PLAN.md` with measured coverage, and the S7 verification skill in `AGENTS.md`.
- **Human Review & Adjustments:** Team approved the incremental plan and structured the work across 5 separated commits; added `mock-maker-subclass` in `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker` to resolve ByteBuddy self-attach failure on JDK 25 with accented Windows user path, and updated JaCoCo from `0.8.12` to `0.8.14` for JDK 25 classfile compatibility.
- **Verification Executed:** `.\mvnw.cmd clean verify` passing 100% (115/115 tests, `BUILD SUCCESS`, 83.3% instruction coverage and 64.1% branch coverage in JaCoCo).

### Entry 2.2 — Hito 2 Formal Closure: Deliberate Defect Evidence, AI-02 Sheet & TEST_PLAN Update (docs/hito2-cierre-verificacion)
- **Date & Milestone:** `2026-12-15` | `Hito 2`
- **Branch / Task:** `main` (`b02dee1`, integrado en PR `#55`) — Execute S6 deliberate defect cycle (`verde → rojo → verde`), create `docs/ai/AI-02-hito-pruebas-verificacion.md`, and update `docs/testing/TEST_PLAN.md` to v0.3 with full 138-test metrics.
- **AI Agent / Model Used:** Antigravity (aplicando `### Skill: Software verification`).
- **AI Proposal Summary:** Proposed executing the deliberate defect cycle on `PropertyService.java` line 113 (`!checkout.isAfter(checkin)` → `checkout.isBefore(checkin)`) verified by `PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError`, creating `docs/ai/AI-02-hito-pruebas-verificacion.md` with Surefire/JaCoCo interpretation, and updating `docs/testing/TEST_PLAN.md` to v0.3 including `Wishlist` (23 tests) and the latest JaCoCo measurements.
- **Human Review & Adjustments:** Human developer reviewed and approved the implementation plan before any file modifications; verified that `PropertyService.java` was restored identically (`git diff -- src/` empty), no tests were added/weakened/deleted, and Git write operations remain strictly manual.
- **Verification Executed:** `.\mvnw.cmd test -Dtest=PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError` (`verde → rojo [AssertionFailedError at line 130] → verde`) and `.\mvnw.cmd clean verify` passing 100% (`138/138` tests across 17 classes, `BUILD SUCCESS`, JaCoCo `82.8%` instructions / `63.6%` branches / `83.3%` lines).
- **Evidence Sheet:** `docs/ai/AI-02-hito-pruebas-verificacion.md`

---

## Milestone 3 - Quality Maintenance (Hito 3 - Mantenimiento de la calidad)

### Entry 3.1 — SonarQube S8 Baseline, PropertyService.search Refactor & S9 Quality Re-analysis (refactor/hito3-property-search-and-sonar)
- **Date & Milestone:** `2026-12-22` | `Hito 3`
- **Task / Issue:** `#71` (continuing PR `#72` in `develop`) — Execute S9 maintenance cycle: apply perfective refactor to `PropertyService.search`, re-run SonarQube analysis (`.\mvnw.cmd clean verify sonar:sonar`), update `docs/quality/QUALITY_PLAN.md` to v1.1 with before/after comparison, and create `docs/ai/AI-03-hito-mantenimiento-calidad.md`.
- **AI Agent / Model Used:** Antigravity (applying `### Skill: Software quality analysis`).
- **AI Proposal Summary:** Proposed extracting `validateSearchFilters`, `validateDates`, and `validateNumericFilters` (explicit `else` branch and single `return` to satisfy `java:S126` and `java:S1142`) in `PropertyService.java` without changing method signatures or Spanish validation messages, re-executing SonarQube against `http://172.20.48.132:9000` (`projectKey=AlohaRent`), and honestly documenting both the real improvements on `#71` and external context shifts (server Quality Profile update from `639` to `604` rules on `2026-12-22`, plus Pagos `#20` already present in `develop` and `4` `MAJOR` `new_violations` causing Quality Gate `ERROR`).
- **Human Review & Adjustments:** Team reviewed and approved the scoped plan prior to edits; kept style noise deferred, verified no production contracts or tests were weakened, and confirmed the SonarQube API readings directly (`Task ID: 9b0dee3d-d2fe-46e5-a87c-a749dd627911`, `Analysis ID: 5866c8fe-215e-4e91-850e-44416939277b`). Note: `PropertyService.java:181` (`java:S109` magic number `5.0`) was moved into `validateNumericFilters` and triggered `1` of the `4` `new_violations` alongside `3× java:S5976` from `UserServiceTest` and `PropertyServiceTest`.
- **Verification Executed:** `.\mvnw.cmd clean verify` (`262/262` tests passing across `17` classes, `BUILD SUCCESS`, JaCoCo `70.3%` instructions / `57.4%` branches across `34` classes; `PropertyService` `83.1%` instructions / `93.2%` branches) and `.\mvnw.cmd clean verify sonar:sonar` (`ANALYSIS SUCCESSFUL`, CE task `SUCCESS`, `0` bugs, `0` vulnerabilities, `95` code smells / `945 min`, Quality Gate `ERROR` due to `new_violations: 4 > 0`).
- **Evidence Sheet:** `docs/ai/AI-03-hito-mantenimiento-calidad.md`

### Entry 3.2 — Final S9 Closure: Payment Suite (#69), New-Code Sonar Fixes, ADR-002/Security Refactor & Documentation Alignment (`chore/67-final-sonar-and-docs`)
- **Date & Milestone:** `2026-12-22` | `Hito 3`
- **Task / Issue:** `#69` (PR `#73`) and `#67` (`chore/67-final-sonar-and-docs`, PR `#75`) — Resolve SonarQube new-code violations, enforce ADR-002 layer separation in `WishlistController` and `PaymentController`, require authentication on `/pagos/**`, re-run SonarQube to achieve Quality Gate `OK`, and align project documentation (`AI-03`, `AI-02`, `QUALITY_PLAN.md`, `TEST_PLAN.md`, `README.md`, `AI_USAGE.md`).
- **AI Agent / Model Used:** Antigravity (applying `### Skill: Software quality analysis` and `### Skill: Software verification`).
- **AI Proposal Summary:** Proposed extracting `MAX_RATING` in `PropertyService` (`java:S109`), parameterizing repetitive test groups in `UserServiceTest` and `PropertyServiceTest` (`java:S5976`), delegating user lookup from `WishlistController` to `UserService` and payment form preparation/defaults from `PaymentController` to `PaymentService.preparePaymentForm` (`PaymentFormData`) per ADR-002, removing public access to `/pagos/**` in `SecurityConfig` with matching security/web/service tests, and synchronizing all final Surefire, JaCoCo, and SonarQube evidence across repository documentation.
- **Human Review & Adjustments:** Team reviewed and approved the scoped refactors, verified that all contracts and security rules were preserved without weakening assertions, confirmed the real SonarQube API results (`Analysis ID: c7007f3f-45db-4e40-a6fe-8aaf9ab02bce`, `Task ID: c5654462-882f-416d-aece-701c25b3c6e2`, `executedAt: 2026-12-22T12:49:04+0000`), and maintained manual control over Git integration and Pull Request approval.
- **Verification Executed:** `.\mvnw.cmd clean verify` (`342/342` tests passing across `20` classes, `0` failures, `0` errors, `0` skipped, `BUILD SUCCESS`; JaCoCo `89.05%` instructions `3406/3825`, `79.81%` branches `344/431`, `88.49%` lines `792/895`, `85.10%` methods `217/255` across `35` classes) and `.\mvnw.cmd clean verify sonar:sonar -Dsonar.scm.disabled=true` (**Quality Gate `OK`**, `over-compliant`, `0` new-code violations, `96.6%` new-code coverage, `0.0%` new-code duplication, `0` bugs, `0` vulnerabilities, `85` code smells / `851 min`, severities `BLOCKER: 1 / CRITICAL: 14 / MAJOR: 48 / MINOR: 22 / INFO: 0`).
- **Evidence Sheet:** `docs/ai/AI-03-hito-mantenimiento-calidad.md`
