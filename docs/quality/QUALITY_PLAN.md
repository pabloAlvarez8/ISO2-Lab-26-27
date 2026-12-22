# Plan de Calidad — AlohaRent (`es.uclm.rental_platform`)

> **Ingeniería del Software II · Laboratorio 2026-2027**
> Documento vivo de calidad del proyecto. Recoge los objetivos de calidad, la deuda técnica conocida, la línea base de SonarQube (S8) y la priorización justificada de incidencias para mantenimiento y evolución.

## 1. Identificación

- **Equipo / empresa:** AlohaRent
- **Integrantes:** Pablo Álvarez Peinado, Daira Lucia Garcia Mendez, Adrián Rafael de la Cruz de la Rosa, Alberto López Alcázar, Daniel Fernandez Palacios
- **Repositorio:** `pabloAlvarez8/ISO2-Lab-26-27`
- **Versión del documento:** 1.1
- **Fecha de actualización:** 2026-12-22
- **Sprint / bloque actual:** Bloque 3 (S9 Mantenimiento de la calidad / Hito 3)

---

## 2. Alcance y objetivos de calidad

Este plan aplica a la base actual en `main` (Spring Boot `3.3.4`, Java `21`, Spring Data JPA + H2, Spring Security y Thymeleaf) y evoluciona junto con las pruebas automatizadas y el análisis estático.

### 2.1. Fiabilidad
- Garantizar el comportamiento correcto de los flujos críticos: registro/login, alta y detalle de inmuebles, búsqueda con disponibilidad por fechas, reservas/cancelaciones, valoraciones y lista de deseos.
- Proteger reglas de negocio e invariantes de dominio (no solapamiento de reservas `CONFIRMED`, coherencia de fechas, capacidad máxima, rango de valoración `0.5`–`5.0`) mediante excepciones controladas y pruebas automatizadas.

### 2.2. Mantenibilidad
- Mantener la separación estricta en capas (`Controller -> Service -> Repository -> Persistence`) definida en ADR-002, sin lógica de negocio ni acceso directo a repositorios en los controladores web.
- Controlar la complejidad ciclomática y cognitiva en servicios y controladores, evitar duplicación de literales o métodos y mantener los diffs acotados y revisables.

### 2.3. Seguridad básica
- No almacenar credenciales, tokens ni secretos en el repositorio (`SONAR_TOKEN` y credenciales gestionados únicamente por variables de entorno locales).
- Validar entradas y roles autorizados en capa de servicio y endpoints (`TENANT`/`LANDLORD` en registro; `LANDLORD` en publicación de inmuebles), manteniendo protección CSRF en formularios POST.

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
- **#71 (PR #72 y rama `refactor/hito3-property-search-and-sonar`):** Extraída constante `LOGIN_URL` en `SecurityConfig` (`java:S1192`), refactorizado `PropertyService.registerProperty` (`5aacc9b`, `java:S1541`) y refactorizado `PropertyService.search` (`8ae953a`, `java:S1541`, `java:S3776`, `java:S1142`, `java:S126`) extrayendo `validateSearchFilters`, `validateDates` y `validateNumericFilters`.

### 3.2. Deuda técnica y limitaciones vigentes
| ID | Descripción | Impacto | Estado / Decisión |
|---|---|---|---|
| DT-01 | Base de datos H2 en memoria (`jdbc:h2:mem:rentaldb`) con `ddl-auto=update` | Los datos creados en ejecución no persisten tras reiniciar | Aceptada temporalmente para el entorno de laboratorio |
| DT-02 | `GET /logout` permitido en `SecurityConfig` | Práctica no recomendada frente a `POST /logout` con CSRF | Mantenida temporalmente para compatibilidad con `SecurityConfigTest` |
| DT-03 | Integración del módulo de Pagos (`#20`, PR #43) en `develop` pendiente de tests (`#69`) y paso a `main` | Eleva la deuda estructural y reduce temporalmente el % global de cobertura en `develop` (`70,3 %` frente a `82,8 %` en `main`) | En curso en `develop`; cobertura pendiente en `#69` |
| DT-04 | Complejidad y bloques repetidos en métodos de reseñas, usuarios, pagos y controladores | Dificulta lectura, pruebas y evolución futura | Parcialmente mitigada en `#71` (`PropertyService`, `SecurityConfig`); pendiente en `ReviewService`, `UserService`, `HomeController` y `Payment*` |

---

## 4. Criterios de revisión y Definition of Done (DoD)

- Compilación y verificación limpia en green: `.\mvnw.cmd clean verify` (`262/262` pruebas Surefire pasando en `17` clases, `0` fallos, `0` errores en `develop`; línea base S8 en `main`: `138/138`).
- Informe de cobertura JaCoCo (`0.8.14`) generado en `target/site/jacoco/jacoco.xml` y revisable en `target/site/jacoco/index.html` (`70,3 %` instrucciones, `57,4 %` ramas, `69,8 %` líneas sobre `34` clases en `develop`; `2662` instrucciones cubiertas frente a `2427` en S8).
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
| `java:S1541`, `java:S3776` | CRITICAL | `service/ReviewService.java:31` (`addReview`) | Complejidad ciclomática `16` y cognitiva `16` por validaciones y cálculo de media acoplados | Aumenta coste de cambios en reglas de valoración | Pendiente para próxima iteración |
| `java:S1541` | CRITICAL | `web/HomeController.java:40`, `service/UserService.java:30`, `service/PropertyService.java:25` | Complejidad ciclomática `13`–`15` por múltiples comprobaciones en un solo método | Mantenibilidad media | **`PropertyService.registerProperty` resuelta (`5aacc9b`, PR `#72`)**; pendientes `HomeController.search` (`CC=15`) y `UserService.registerUser` (`CC=14`) |
| `java:S1541`, `java:S3776` | CRITICAL | `web/PaymentController.java:40`, `service/PaymentService.java:37, 109` | Complejidad ciclomática `13`–`19` y cognitiva `18`–`27` en módulo de Pagos (`#20`, solo en `develop`) | Dificulta mantenimiento y pruebas del módulo de pagos | Pendiente (junto con `#69`) |
| `java:S1166` | MAJOR (`9` en S8) | `BookingController`, `PropertyController`, `WishlistController`, `AuthController` | Captura de excepciones para flash attributes sin registro en log | Oculta trazas en servidor ante fallos inesperados | Regla desactivada en el perfil del servidor (`2026-12-22`); deuda funcional sigue siendo recomendable corregir con SLF4J |

### 6.2. Prioridad media (deuda acotada de diseño o limpieza)
| Regla | Sev. | Ubicación | Problema / Causa | Impacto real | Decisión |
|---|---|---|---|---|---|
| `java:S1192` | CRITICAL (`5` en S8 / `5` en S9) | `BookingController` (`62, 67`), `PropertyController` (`38`), `WishlistController` (`48`), `PaymentController` (`83`), `SecurityConfig` (`22`) | Literales repetidos (`"redirect:/login"`, `"loggedUser"`, `"error"`, `"holderName"`, `"/login"`) | Riesgo menor de erratas al renombrar rutas o atributos de sesión | **`SecurityConfig` resuelta (`865b921`, PR `#72`)**; `PaymentController` (`"holderName"`) entra desde `develop`; pendientes en controladores |
| `java:S109` | MAJOR (`26` en S9) | `PropertyService.java:181` (`5.0`), `ReviewService.java` y otros | Números mágicos sin constante nombrada | Menor expresividad; en `PropertyService.java:181` dispara `new_violations` en el Quality Gate tras mover `5.0` al helper | Extraer constantes de dominio en próxima limpieza |
| `java:S5976` | MAJOR (`4` en S9) | `UserServiceTest.java:330, 476`, `PropertyServiceTest.java:268` (+1) | Grupos de tests muy similares susceptibles de parametrización (`3` de ellos en código nuevo) | Causa principal del estado `ERROR` en `new_violations` del Quality Gate | Evaluar uso de `@ParameterizedTest` en revisión de pruebas |
| `java:S4144`, `java:S1448`, `java:S2047` | MAJOR | `domain/Property.java` (`12, 210, 218, 222`) | Getters booleanos duplicados (`getAvailable`/`isAvailable`, `getDirectBooking`/`isDirectBooking`) y `37` métodos en la entidad | Duplicación menor heredada por compatibilidad entre vistas y servicios | Revisar tras unificar uso en plantillas Thymeleaf |
| `java:S2208` | CRITICAL (`3`) | `Booking.java:4`, `User.java:3`, `BookingController.java:18` | Imports con comodín (`*`) | Legibilidad / riesgo menor de colisión de nombres | Sustituir por imports explícitos |
| `java:S107` | MAJOR (`7` en S8 / `9` en S9) | `Property.java`, `PropertyRepository.java`, `PropertyService.java` (`93, 106, 191`) | Más de 7 parámetros en búsqueda y constructores | Dificulta llamadas posicionales | Aceptada temporalmente; encapsular en DTO/criterio de búsqueda en futura evolución |
| `java:S2699` | BLOCKER (`1`) | `RentalPlatformApplicationTests.java:10` | Test `contextLoads()` sin aserción explícita | Verifica arranque de contexto Spring; impacto funcional nulo | Aceptada o añadir aserción de beans críticos si se revisa suite |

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

## 8. Comparación antes/después (S8 → S9) y revisión

> **Nota metodológica sobre comparabilidad:** entre S8 (`main` `b02dee1`, `2026-12-17`) y S9 (`develop` `dd45b4e` + `8ae953a`, `2026-12-22`) existen dos cambios de contexto externos al refactor de `#71`:
> 1. La base analizada en S9 es `develop`, que incluye el módulo de Pagos (`#20`, sin suite de tests `#69` todavía) y ampliaciones de pruebas (`#59`, `#60`, `#61`, `#62`, `#63`).
> 2. El servidor SonarQube actualizó el Quality Profile `Software&Solutions` el `2026-12-22T09:32:43+0000` (`639` → `604` reglas activas), retirando reglas de estilo (`S1106`, `S1120`, `S2698`, `S3578`, `S1451`) y otras como `S1166`, `S1142` y `S126`.

- **Analysis ID / Task ID S9:** `5866c8fe-215e-4e91-850e-44416939277b` / `9b0dee3d-d2fe-46e5-a87c-a749dd627911` (`status: SUCCESS`, `0` warnings, `2026-12-22T11:58:21+0000`).

| Dimensión | Línea base S8 (`2026-12-17`, `main`) | Estado tras S9 (`2026-12-22`, `develop` + `8ae953a`) | Variación / Interpretación |
|---|---|---|---|
| Quality Profile (Java) | `Software&Solutions` (`639` reglas) | `Software&Solutions` (`604` reglas) | `-35` reglas en servidor (explica la mayor parte de la caída de smells) |
| Quality Gate | `OK` (`PASS`) | `ERROR` (`new_violations: 4 > 0`) | Pasan 5/6 condiciones (`new_coverage: 94,7 %`, `new_duplicated_lines_density: 0,0 %`, `new_blocker/critical: 0`, `new_maintainability_rating: A`); fallan 4 `MAJOR` en código nuevo (`1× java:S109` en `PropertyService.java:181` y `3× java:S5976` en `UserServiceTest`/`PropertyServiceTest`) |
| Bugs / Vulnerabilidades | `0 / 0` | `0 / 0` | Sin regresiones (`0 / 0`) |
| Code Smells (totales) | `1152` (`3572 min` / `59 h 32 min`) | `95` (`945 min` / `15 h 45 min`) | `-1057` (`-2627 min`), principalmente por el cambio de perfil en servidor |
| Severidades clásicas (`BLOCKER / CRITICAL / MAJOR / MINOR / INFO`) | `33 / 15 / 105 / 967 / 32` | `1 / 17 / 55 / 22 / 0` | `BLOCKER` baja por retirada de `S1451` (cabeceras); `CRITICAL` sube de `15` a `17` por la entrada de `PaymentController`/`PaymentService` (`#20`) pese a resolverse `#71` |
| Severidades CCT (`HIGH / MEDIUM / LOW`) | `49 / 104 / 999` | `18 / 55 / 22` | Coherente con retirada de ruido de estilo |
| `PropertyService.search` (`#71`) | `CC=20`, `CogC=21`, `8` returns (`S1541`, `S3776`, `S1142`, `S126`) | **0 incidencias de complejidad** (`1× java:S109` en línea `181`) | **Mejora directa del refactor `8ae953a`** |
| `PropertyService.registerProperty` (`#71`) | `CC=13` (`java:S1541`) | **0 incidencias** | **Mejora directa de `5aacc9b` (PR `#72`)** |
| `SecurityConfig` (`#71`) | `java:S1192` (`"/login"`) | **0 incidencias** | **Mejora directa de `865b921` (PR `#72`)** |
| Pruebas automatizadas (Surefire) | `138/138` (`17` clases) | `262/262` (`17` clases) | `+124` tests (`0` fallos, `0` errores, `0` omitidos) |
| Cobertura JaCoCo (instr. / ramas / líneas) | `82,8 %` (`2427/2931`) / `63,6 %` (`215/338`) / `83,3 %` (`573/688`) (`27` clases) | `70,3 %` (`2662/3785`) / `57,4 %` (`252/439`) / `69,8 %` (`625/895`) (`34` clases) | `+235` instrucciones y `+37` ramas cubiertas; baja el % global por las `7` clases nuevas de Pagos (`#20`) sin tests aún (`#69`) |
| `PropertyService` (JaCoCo) | — | `83,1 %` instr. (`285/343`), `93,2 %` ramas (`69/74`), `87,3 %` líneas (`62/71`) | Validaciones extraídas ampliamente cubiertas |

### Próxima revisión
- Resolver `#69` (tests de Pagos) para recuperar cobertura global en `develop`, extraer constante para `5.0` en `PropertyService.java:181` (`java:S109`), evaluar parametrización de tests (`java:S5976` en `UserServiceTest` y `PropertyServiceTest`) y abordar `ReviewService.addReview`, `UserService.registerUser`, `HomeController.search` y `PaymentController`/`PaymentService`.


