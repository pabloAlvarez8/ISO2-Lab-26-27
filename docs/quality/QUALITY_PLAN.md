# Plan de Calidad — AlohaRent (`es.uclm.rental_platform`)

> **Ingeniería del Software II · Laboratorio 2026-2027**
> Documento vivo de calidad del proyecto. Recoge los objetivos de calidad, la deuda técnica conocida, la línea base de SonarQube (S8) y la priorización justificada de incidencias para mantenimiento y evolución.

## 1. Identificación

- **Equipo / empresa:** AlohaRent
- **Integrantes:** Pablo Álvarez Peinado, Daira Lucía García Méndez, Adrián Rafael de la Cruz de la Rosa, Alberto López Alcázar, Daniel Fernández Palacios
- **Repositorio:** `pabloAlvarez8/ISO2-Lab-26-27`
- **Versión del documento:** 1.4
- **Fecha de actualización:** 2026-12-22
- **Sprint / bloque actual:** Bloque 3 (S9–S10 Mantenimiento de la calidad y cierre final — `0 BLOCKER / 0 CRITICAL`)

---

## 2. Alcance y objetivos de calidad

Este plan aplica a la base actual en `develop` (tomando como línea base histórica S8 la rama `main`; Spring Boot `3.3.4`, Java `21`, Spring Data JPA + H2, Spring Security y Thymeleaf) y evoluciona junto con las pruebas automatizadas y el análisis estático.

### 2.1. Fiabilidad
- Garantizar el comportamiento correcto de los flujos críticos: registro/login, alta y detalle de inmuebles, búsqueda con disponibilidad por fechas, reservas/cancelaciones, valoraciones, lista de deseos y pasarela de pagos.
- Proteger reglas de negocio e invariantes de dominio (no solapamiento de reservas `CONFIRMED`, coherencia de fechas, capacidad máxima, rango de valoración `0.5`–`5.0`) mediante excepciones controladas y pruebas automatizadas.

### 2.2. Mantenibilidad
- Mantener la separación estricta en capas (`Controller -> Service -> Repository -> Persistence`) definida en ADR-002, sin lógica de negocio ni acceso directo a repositorios en los controladores web.
- Controlar la complejidad ciclomática y cognitiva en servicios y controladores, evitar duplicación de literales o métodos y mantener los diffs acotados y revisables.

### 2.3. Seguridad básica
- No almacenar credenciales, tokens ni secretos en el repositorio (`SONAR_TOKEN` y credenciales gestionados únicamente por variables de entorno locales).
- Validar entradas y roles autorizados en capa de servicio y endpoints (`TENANT`/`LANDLORD` en registro; `LANDLORD` en publicación de inmuebles; autenticación obligatoria en `/pagos/**` y `/profile`), manteniendo protección CSRF en formularios POST.

### 2.4. Usabilidad y reproducibilidad
- Asegurar que el proyecto compila y verifica de forma reproducible con `.\mvnw.cmd clean verify` sin depender del IDE.
- Mostrar mensajes claros y controlados en las vistas Thymeleaf ante errores de validación o dominio.

---

## 3. Deuda técnica y problemas conocidos

### 3.1. Deuda técnica ya resuelta
- **#44 (PR #48):** Búsqueda por rango de fechas ya excluye alojamientos con reservas `CONFIRMED` solapadas (`NOT EXISTS`).
- **#45 (PR #49):** Eliminada auto-invocación `@Transactional` en `BookingService` (`java:S6809`) y configuradas relaciones `@ManyToOne` de `Booking` con `FetchType.LAZY` y `@EntityGraph`.
- **#46 (PR #54):** Eliminado acceso directo a `PropertyRepository` y `UserRepository` desde `PropertyController` y `BookingController` (ADR-002).
- **#47 (PR #53):** Restringidos los roles permitidos en `UserService.registerUser` (`TENANT`/`LANDLORD`) y exigido rol `LANDLORD` en `POST /inmuebles/alta`.
- **#71 (PR #72 y PR #74):** Extraída constante `LOGIN_URL` en `SecurityConfig` (`java:S1192`), refactorizado `PropertyService.registerProperty` (`5aacc9b`, `java:S1541`) y refactorizado `PropertyService.search` (`8ae953a`, `java:S1541`, `java:S3776`, `java:S1142`, `java:S126`) extrayendo `validateSearchFilters`, `validateDates` y `validateNumericFilters`.
- **#69 (PR #73):** Incorporada la suite completa del módulo de Pagos (`PaymentRepositoryTest`, `PaymentServiceTest` y `PaymentControllerTest`), cubriendo `FP-06` y recuperando la cobertura global JaCoCo por encima de la línea base S8.
- **#67 (rama `chore/67-final-sonar-and-docs`, PR #75):** Extraída la constante `MAX_RATING` en `PropertyService` (`61c61a6`, `java:S109`), parametrizados los grupos repetitivos en `UserServiceTest` y `PropertyServiceTest` (`57c9406`, `java:S5976`), delegada la resolución de usuario de `WishlistController` a `UserService` (`a2c5829`, ADR-002), movida la preparación y valores por defecto del formulario de pago de `PaymentController` a `PaymentService.preparePaymentForm` (`e86fcf5`, ADR-002) y restringido el acceso a `/pagos/**` a usuarios autenticados en `SecurityConfig` (`d67a640`), alcanzando **Quality Gate `OK`** con `0` incidencias en código nuevo y `85` code smells totales (`851 min`).
- **PR #76:** Añadida consulta agregada `IN` (`PaymentRepository` → `PaymentService.getPaidBookingIds` → `BookingController`) para mostrar el estado `✓ Pagada` y ocultar el botón `Pagar` en `/my-bookings` (`+3` tests, total `345/345`).
- **#78 (rama `refactor/sonar-blocker-critical-and-retro`):** Resueltas las **15 incidencias `BLOCKER` y `CRITICAL`** pendientes en SonarQube y el único Security Hotspot (`java:S5852` ReDoS en `PaymentService`): aserción explícita en `RentalPlatformApplicationTests`, sustitución de imports con comodín (`java:S2208`) y extracción de literales duplicados (`java:S1192`) en `ede5e5e`; reducción de complejidad en `UserService.registerUser` y `ReviewService.addReview` (`64fb0ed`); reducción de complejidad en `PaymentService` y `HomeController.search` (`be37576`); uso explícito de `Locale.ROOT` al parsear métodos de pago (`4fa9b70`); y sustitución de la expresión regular de validación de correo PayPal por comprobación lineal sin backtracking (`isValidPaypalEmail`). Resultado verificado: **`0 BLOCKER / 0 CRITICAL`**, **`0` Security Hotspots**, **`50` code smells totales (`608 min`)** y **Quality Gate `OK`**.

### 3.2. Deuda técnica y limitaciones vigentes
| ID | Descripción | Impacto | Estado / Decisión |
|---|---|---|---|
| DT-01 | Base de datos H2 en memoria (`jdbc:h2:mem:rentaldb`) con `ddl-auto=update` | Los datos creados en ejecución no persisten tras reiniciar | Aceptada temporalmente para el entorno de laboratorio |
| DT-02 | `GET /logout` permitido en `SecurityConfig` | Práctica no recomendada frente a `POST /logout` con CSRF | Mantenida temporalmente para compatibilidad con `SecurityConfigTest` |
| DT-03 | Integración del módulo de Pagos (`#20`, PR #43) y su suite de tests (`#69`, PR #73) en `develop` pendiente de paso a `main` | Cobertura consolidada en `develop` (`89,8 %` instrucciones, `80,4 %` ramas) | Suite `#69` y refactors `#78` completados en `develop`; pendiente únicamente integración final a `main` |
| DT-04 | Code smells residuales de severidad `MAJOR` (`32`) y `MINOR` (`18`) sin impacto funcional (literales numéricos menores `S109`, parámetros de búsqueda `S107`, getters defensivos en `Property`) | Impacto bajo; sin bugs, vulnerabilidades, Security Hotspots ni incidencias `BLOCKER`/`CRITICAL` | Resuelta toda la deuda de complejidad crítica y ReDoS en `#71`, `#67` y `#78`; deuda residual aceptada de forma consciente para cierre S10 |

---

## 4. Criterios de revisión y Definition of Done (DoD)

- Compilación y verificación limpia en green: `.\mvnw.cmd clean verify` (`345/345` pruebas Surefire pasando en `20` clases, `0` fallos, `0` errores; línea base S8 en `main`: `138/138`).
- Informe de cobertura JaCoCo (`0.8.14`) generado en `target/site/jacoco/jacoco.xml` y revisable en `target/site/jacoco/index.html` (`89,8 %` instrucciones `3573/3978`, `80,4 %` ramas `344/428`, `89,2 %` líneas `839/941`, `86,4 %` métodos `241/279` sobre `35/35` clases ejercitadas).
- Todo cambio entra mediante rama específica, commits atómicos y Pull Request revisada por pares, sin secretos ni credenciales en el historial.

---

## 5. Línea base de calidad en SonarQube (S8)

### 5.1. Identificación del análisis
- **Fecha del análisis:** 2026-12-17 (`17:51:46 CET`)
- **Rama / commit analizado:** `chore/sonar-quality-baseline` (`c5ee0f6`, base funcional `main` `b02dee1`)
- **Servidor SonarQube:** `http://172.20.48.132:9000` (v10.4.1.88267)
- **Project Key:** `AlohaRent` (`rental-platform`)
- **Analysis ID / Task ID:** `334929a6-e33a-400c-bed2-28eb690303b3` / `9c6a4ea5-a996-4f0d-bdba-16bb0a79ac9a` (`status: SUCCESS`, `0` warnings)
- **Comando ejecutado:** `.\mvnw.cmd clean verify sonar:sonar` (con `$env:SONAR_TOKEN` en entorno de usuario)

### 5.2. Quality Profile y Quality Gate
- **Quality Profile (Java):** `Software&Solutions` (`639` reglas activas, actualizado `2026-12-15`)
- **Quality Profiles restantes (XML, HTML, Text, Secrets):** `Sonar way`
- **Estado del Quality Gate:** `OK` (`PASS`, `ignoredConditions: false`)

### 5.3. Métricas de partida (línea base)
| Indicador | Valor observado | Fuente |
|---|---|---|
| Bugs (`BUG`) | `0` | SonarQube (`api/issues/search`) |
| Vulnerabilidades (`VULNERABILITY`) | `0` | SonarQube (`api/issues/search`) |
| Code Smells (`CODE_SMELL`) | `1152` (`1152` en `MAINTAINABILITY`) | SonarQube (`api/issues/search`) |
| Esfuerzo estimado de deuda técnica | `3572 min` (`59 h 32 min`) | SonarQube (`effortTotal`) |
| Severidades clásicas (`BLOCKER / CRITICAL / MAJOR / MINOR / INFO`) | `33 / 15 / 105 / 967 / 32` | SonarQube (`api/issues/search`) |
| Severidades de impacto CCT (`HIGH / MEDIUM / LOW`) | `49 / 104 / 999` | SonarQube (`api/issues/search`) |
| Pruebas automatizadas (Surefire) | `138` ejecutadas (`0` fallos, `0` errores, `0` omitidos en `17` clases) | Maven Surefire (`target/surefire-reports`) |
| Cobertura JaCoCo importada (`jacoco.xml`) | `82,8 %` instrucciones (`2427/2931`), `63,6 %` ramas (`215/338`), `83,3 %` líneas (`573/688`) en `27` clases | JaCoCo `0.8.14` + `Sensor JaCoCo XML Report Importer` |
| Líneas de código (`ncloc`), duplicación y Security Hotspots agregados | Ver dashboard web (`http://172.20.48.132:9000/dashboard?id=AlohaRent`) | Acceso REST restringido para token de análisis (`403`) |

### 5.4. Lectura crítica de la línea base
- **Fiabilidad y seguridad estática:** `0` bugs y `0` vulnerabilidades abiertas en el análisis inicial.
- **Mantenibilidad:** las `1152` incidencias se concentran en `CODE_SMELL`. El volumen está fuertemente inflado por reglas de estilo/formato del perfil `Software&Solutions` (`java:S1106` llave en nueva línea: `311`; `java:S1120` indentación: `303`; `java:S2698` mensajes en aserciones JUnit: `171`; `java:S3578` nombres de tests: `133`; `java:S1451` cabecera de fichero: `32`), que por sí solas suman **950 de las 1152 incidencias (82,5 %)** sin implicar defectos funcionales.
- **Incidencias estructurales reales:** quitando el ruido puramente de estilo/cabecera, destacan problemas reales de complejidad (`java:S1541`, `java:S3776`), exceso de parámetros (`java:S107`), literales duplicados (`java:S1192`), excepciones capturadas sin registro (`java:S1166`), métodos duplicados/firma en `Property` (`java:S4144`, `java:S1448`, `java:S2047`) y un test de arranque sin aserción (`java:S2699`).

---

## 6. Registro e interpretación de incidencias priorizadas

### 6.1. Prioridad alta (afectan mantenibilidad, testabilidad o diagnóstico de fallos)
| Regla | Sev. | Ubicación | Problema / Causa | Impacto real | Decisión |
|---|---|---|---|---|---|
| `java:S1541`, `java:S3776`, `java:S1142` | CRITICAL / MAJOR | `service/PropertyService.java:97` (`search`) | Complejidad ciclomática `20` (>10), cognitiva `21` (>15) y `8` `return` (>3) al validar fechas, huéspedes, precio, valoración y reseñas en un único método | Dificultaba mantener y ampliar filtros de búsqueda sin riesgo de regresión | **Resuelta en S9 (`8ae953a`, `#71`)**: extraídos `validateSearchFilters`, `validateDates` y `validateNumericFilters`; `0` incidencias de complejidad restantes |
| `java:S1541`, `java:S3776` | CRITICAL | `service/ReviewService.java:31` (`addReview`) | Complejidad ciclomática `16` y cognitiva `16` por validaciones y cálculo de media acoplados | Aumentaba coste de cambios en reglas de valoración | **Resuelta en S10 (`64fb0ed`, `#78`)**: extraídas validaciones privadas; `0` incidencias `CRITICAL` |
| `java:S1541` | CRITICAL | `web/HomeController.java:40`, `service/UserService.java:30`, `service/PropertyService.java:25` | Complejidad ciclomática `13`–`15` por múltiples comprobaciones en un solo método | Mantenibilidad media | **Resueltas las 3**: `PropertyService.registerProperty` (`5aacc9b`, `#71`), `UserService.registerUser` (`64fb0ed`, `#78`) y `HomeController.search` (`be37576`, `#78`) |
| `java:S1541`, `java:S3776` | CRITICAL | `web/PaymentController.java:40`, `service/PaymentService.java:37, 109` | Complejidad ciclomática `13`–`19` y cognitiva `18`–`27` en módulo de Pagos (`#20`) | Dificultaba mantenimiento del módulo de pagos | **Resueltas**: `#69` (PR `#73`), `PaymentController.showPaymentForm` (`e86fcf5`, `#67`) y complejidad de `PaymentService` (`be37576`, `4fa9b70`, `#78`) |
| `java:S1166` | MAJOR (`9` en S8) | `BookingController`, `PropertyController`, `WishlistController`, `AuthController` | Captura de excepciones para flash attributes sin registro en log | Oculta trazas en servidor ante fallos inesperados | Regla desactivada en el perfil del servidor (`2026-12-22`); deuda funcional sigue siendo recomendable corregir con SLF4J |

### 6.2. Prioridad media (deuda acotada de diseño o limpieza)
| Regla | Sev. | Ubicación | Problema / Causa | Impacto real | Decisión |
|---|---|---|---|---|---|
| `java:S1192` | CRITICAL (`5` en S8 / `5` en S9) | `BookingController`, `PropertyController`, `WishlistController`, `PaymentController`, `SecurityConfig` | Literales repetidos (`"redirect:/login"`, `"loggedUser"`, `"error"`, `"holderName"`, `"/login"`) | Riesgo menor de erratas al renombrar rutas o atributos de sesión | **Resueltas todas**: `SecurityConfig` (`865b921`, `#71`) y controladores restantes (`ede5e5e`, `#78`) |
| `java:S109` | MAJOR | `ReviewService.java` y otros | Números mágicos sin constante nombrada | Menor expresividad | **`PropertyService.java:181` (`5.0`) resuelta en `61c61a6` (`MAX_RATING`)**; restantes `MAJOR` pospuestas de forma consciente |
| `java:S5976` | MAJOR (`1` en S9 final) | Restante fuera de código nuevo | Grupos de tests muy similares susceptibles de parametrización | Causó `new_violations` en la primera pasada de S9 | **Resueltas las 3 incidencias de código nuevo en `57c9406`** (`UserServiceTest` y `PropertyServiceTest` con `@ParameterizedTest`) |
| `java:S4144`, `java:S1448`, `java:S2047` | MAJOR | `domain/Property.java` (`12, 210, 218, 222`) | Getters booleanos duplicados (`getAvailable`/`isAvailable`, `getDirectBooking`/`isDirectBooking`) y `37` métodos en la entidad | Duplicación menor heredada por compatibilidad entre vistas y servicios | Revisar tras unificar uso en plantillas Thymeleaf |
| `java:S2208` | CRITICAL (`3`) | `Booking.java:4`, `User.java:3`, `BookingController.java:18` | Imports con comodín (`*`) | Legibilidad / riesgo menor de colisión de nombres | **Resueltas en S10 (`ede5e5e`, `#78`)**: sustituidas por imports explícitos |
| `java:S107` | MAJOR (`7` en S8 / `9` en S9) | `Property.java`, `PropertyRepository.java`, `PropertyService.java` | Más de 7 parámetros en búsqueda y constructores | Dificulta llamadas posicionales | Aceptada temporalmente; encapsular en DTO/criterio de búsqueda en futura evolución |
| `java:S2699` | BLOCKER (`1`) | `RentalPlatformApplicationTests.java:10` | Test `contextLoads()` sin aserción explícita | Verifica arranque de contexto Spring | **Resuelta en S10 (`ede5e5e`, `#78`)**: añadida aserción explícita de arranque de contexto (`0 BLOCKER`) |

### 6.3. Prioridad baja / pospuestas con justificación
- **Reglas de estilo y convenciones del perfil `Software&Solutions` (`950` incidencias en S8, 82,5 %):** `java:S1106` (`311`), `java:S1120` (`303`), `java:S2698` (`171`), `java:S3578` (`133`) y `java:S1451` (`32`). **Actualización S9:** el servidor actualizó el perfil `Software&Solutions` el `2026-12-22T09:32:43+0000` (`639 → 604` reglas activas), desactivando estas reglas de estilo; la bajada de `1152` a `95` incidencias responde principalmente a ese cambio de perfil y **no** se atribuye al refactor.
- **Documentación de paquetes (`java:S1228`, `8`) y `var` (`java:S6212`, `32` INFO en S8):** pospuestas por impacto nulo en fiabilidad o mantenibilidad crítica.

---

## 7. Candidatos para Hito 3 (S9 · Mantenimiento)

1. **Candidato 1 (principal): `PropertyService.search` (`java:S1541`, `java:S3776`, `java:S1142`)**
   - **Motivo:** método más complejo del núcleo (`CC=20`, `CogC=21`, `8` returns) en un flujo crítico ya protegido por `PropertyServiceTest` y `HomeControllerTest`.
   - **Intervención prevista:** refactorización perfectiva extrayendo métodos privados de validación (`validateDates`, `validateNumericFilters`) sin alterar firmas ni reglas, reduciendo complejidad por debajo del umbral (`<=10` / `<=15`) y verificando regresión + nuevo escaneo Sonar.
2. **Candidato 2: `ReviewService.addReview` (`java:S1541`, `java:S3776`)**
   - **Motivo:** complejidad `16` en validación y recálculo de valoración, protegida por `ReviewServiceTest`.

---

## 8. Comparación antes/después (S8 → S9 → S10) y revisión

> **Nota metodológica sobre comparabilidad:** entre S8 (`main` `b02dee1`, `2026-12-17`) y S9/S10 (`develop` + `#71`, PR `#73` de `#69`, `#67`, PR `#76` y `#78`, `2026-12-22`) existen dos cambios de contexto externos al refactor inicial de `#71`:
> 1. La base analizada en S9 y S10 es `develop`, que incorpora el módulo de Pagos (`#20`) y las ampliaciones de pruebas (`#59`–`#63`); en la pasada intermedia S9 (`8ae953a`) aún faltaba la suite de Pagos (`#69`), ya integrada mediante **PR `#73`** antes del cierre S9 (`d67a640`).
> 2. El servidor SonarQube actualizó el Quality Profile `Software&Solutions` el `2026-12-22T09:32:43+0000` (`639` → `604` reglas activas), retirando reglas de estilo (`S1106`, `S1120`, `S2698`, `S3578`, `S1451`) y otras como `S1166`, `S1142` y `S126`.

- **Analysis ID / Task ID S9 (intermedia tras `#71`):** `5866c8fe-215e-4e91-850e-44416939277b` / `9b0dee3d-d2fe-46e5-a87c-a749dd627911` (`status: SUCCESS`, `0` warnings, `2026-12-22T11:58:21+0000`).
- **Analysis ID / Task ID S9 final (tras PR `#73` y `#67` en `d67a640`):** `c7007f3f-45db-4e40-a6fe-8aaf9ab02bce` / `c5654462-882f-416d-aece-701c25b3c6e2` (`status: SUCCESS`, `2026-12-22T12:49:04+0000`, `PREVIOUS_VERSION` desde `2026-12-17T16:51:34+0000`; ejecutado con `-Dsonar.scm.disabled=true` por limitación de JGit en git worktrees).
- **Analysis ID / Task ID S10 final (tras PR `#76`, `#78` y corrección ReDoS en `PaymentService`):** `c7e2d976-f7e7-4a2a-8025-ea208c90ecda` / `abc3df17-9f5e-4c2b-bde4-dc6c0c583a05` (`status: SUCCESS`, `2026-12-22`).

| Dimensión | Línea base S8 (`2026-12-17`, `main`) | S9 intermedia (`develop` + `8ae953a`) | S9 final (`d67a640`) | S10 final (`#78`) | Variación / Interpretación |
|---|---|---|---|---|---|
| Quality Profile (Java) | `Software&Solutions` (`639` reglas) | `Software&Solutions` (`604` reglas) | `Software&Solutions` (`604` reglas) | `Software&Solutions` (`604` reglas) | `-35` reglas en servidor respecto a S8 |
| Quality Gate | `OK` (`PASS`) | `ERROR` (`new_violations: 4 > 0`) | `OK` (`over-compliant`) | **`OK`** | **`0` incidencias nuevas**, `new_maintainability_rating: A`, `new_coverage: 93,5 %` (`>= 75 %`), `new_duplicated_lines_density: 0,0 %` (`<= 3 %`), `new_blocker/critical: 0` |
| Incidencias en código nuevo | — | `4` (`1× S109`, `3× S5976`) | `0` | **`0`** | Mantenido en `0` tras las refactorizaciones de `#67`, PR `#76` y `#78` |
| Bugs / Vulnerabilidades | `0 / 0` | `0 / 0` | `0 / 0` | **`0 / 0`** | Sin regresiones (`0 / 0`) y `0` Security Hotspots (resuelto `java:S5852` en `PaymentService`) |
| Code Smells (totales) | `1152` (`3572 min` / `59 h 32 min`) | `95` (`945 min` / `15 h 45 min`) | `85` (`851 min` / `14 h 11 min`) | **`50` (`608 min` / `10 h 08 min`)** | **`-35` smells y `-243 min` respecto a S9 final** (`-45` smells respecto a S9 intermedia) |
| Severidades clásicas (`BLOCKER / CRITICAL / MAJOR / MINOR / INFO`) | `33 / 15 / 105 / 967 / 32` | `1 / 17 / 55 / 22 / 0` | `1 / 14 / 48 / 22 / 0` | **`0 / 0 / 32 / 18 / 0`** | **Eliminadas el 100 % de incidencias `BLOCKER` (`1 → 0`) y `CRITICAL` (`14 → 0`)** además de `-16 MAJOR` y `-4 MINOR` |
| Complejidad crítica (`PropertyService`, `ReviewService`, `UserService`, `PaymentService`, `HomeController`) | `S1541`/`S3776` en núcleo | `PropertyService` resuelto | `PaymentController` resuelto | **`0` incidencias `CRITICAL`** | Complejidad reducida en todos los servicios y controladores críticos (`#71`, `#67`, `#78`) |
| Pruebas automatizadas (Surefire) | `138/138` (`17` clases) | `262/262` (`17` clases) | `342/342` (`20` clases) | **`345/345` (`20` clases)** | `+3` tests en PR `#76` (`+207` frente a S8; `0` fallos, `0` errores, `0` omitidos) |
| Cobertura JaCoCo (instr. / ramas / líneas) | `82,8 %` (`2427/2931`) / `63,6 %` (`215/338`) / `83,3 %` (`573/688`) (`27` clases) | `70,3 %` (`2662/3785`) / `57,4 %` (`252/439`) / `69,8 %` (`625/895`) (`34` clases) | `89,0 %` (`3406/3825`) / `79,8 %` (`344/431`) / `88,5 %` (`792/895`) (`35/35` clases) | **`89,8 %` (`3573/3978`) / `80,4 %` (`344/428`) / `89,2 %` (`839/941`) (`35/35` clases)** | **`+0,8 pp` instrucciones y `+0,6 pp` ramas** frente a S9 final; supera ampliamente la línea base S8 |

### Próxima revisión
- Integrar la PR de cierre S10 (`#78`) en `develop` y completar el merge final de `develop` en `main` para la entrega y defensa (véase también [`docs/retrospective/README.md`](../retrospective/README.md)).


