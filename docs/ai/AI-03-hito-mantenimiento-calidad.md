# AI-03 — Hito 3 · Mantenimiento de la calidad

> **Ingeniería del Software II · Laboratorio 2026-2027**
>
> Esta ficha documenta la ejecución y cierre del **Hito 3 de IA agéntica** (sesiones S8 y S9).
>
> Recoge el punto de partida tras la línea base de SonarQube (S8), el diagnóstico humano previo, el análisis asistido aplicando **`### Skill: Software quality analysis`**, la comparación humano–agente, la refactorización perfectiva acotada sobre `#71`, la verificación de regresión (`.\mvnw.cmd clean verify`), el nuevo análisis en SonarQube (S9) y la evaluación honesta del Quality Gate y de la deuda técnica pendiente.

---

## 1. Identificación

- **Equipo / empresa:** AlohaRent
- **Integrantes:**
  - Pablo Álvarez Peinado
  - Daira Lucia Garcia Mendez
  - Adrián Rafael de la Cruz de la Rosa
  - Alberto López Alcázar
  - Daniel Fernandez Palacios
- **Repositorio:** `pabloAlvarez8/ISO2-Lab-26-27`
- **Issues / referencias relacionadas:** `#71` (PR `#72` en `develop` + refactor `PropertyService.search`), `docs/quality/QUALITY_PLAN.md` (`v1.0 → v1.1`)
- **Base analizada en S8:** `main` (`b02dee1`) / `chore/sonar-quality-baseline` (`c5ee0f6`) — `2026-12-17`
- **Base analizada en S9:** `develop` (`dd45b4e`) / `refactor/hito3-property-search-and-sonar` (`8ae953a`) — `2026-12-22`
- **Servidor SonarQube:** `http://172.20.48.132:9000` (`v10.4.1.88267`, `Project Key: AlohaRent`)
- **Fecha de cierre:** `2026-12-22`

---

## 2. Punto de partida y evidencia S8

En la sesión S8 se integró `sonar-maven-plugin` (`4.0.0.4121`) y las propiedades `sonar.projectKey`, `sonar.host.url` y `sonar.coverage.jacoco.xmlReportPaths` en `pom.xml`, junto con la versión inicial de `docs/quality/QUALITY_PLAN.md` (`v1.0`) y la habilidad S8 en `AGENTS.md`.

### Resultados reales de la línea base S8 (`2026-12-17`)

- **Analysis ID / Task ID:** `334929a6-e33a-400c-bed2-28eb690303b3` / `9c6a4ea5-a996-4f0d-bdba-16bb0a79ac9a` (`status: SUCCESS`, `0` warnings).
- **Quality Profile (Java):** `Software&Solutions` (`639` reglas activas, actualizado `2026-12-15`).
- **Quality Gate:** `OK` (`PASS`, `ignoredConditions: false`).
- **Tipos:** `0` BUG, `0` VULNERABILITY, `1152` CODE_SMELL (`1152` en `MAINTAINABILITY`), esfuerzo total `3572 min` (`59 h 32 min`).
- **Severidades clásicas:** `33` BLOCKER, `15` CRITICAL, `105` MAJOR, `967` MINOR, `32` INFO.
- **Severidades de impacto CCT:** `49` HIGH, `104` MEDIUM, `999` LOW.
- **Surefire / JaCoCo (`0.8.14`):** `138/138` pruebas (`17` clases); `82,8 %` instrucciones (`2427/2931`), `63,6 %` ramas (`215/338`), `83,3 %` líneas (`573/688`) en `27` clases.
- **Nota de acceso REST:** el token de análisis de proyecto permite consultar `api/ce/task`, `api/qualitygates/project_status`, `api/qualityprofiles/search` y `api/issues/search`, pero devuelve `403 Forbidden` en `api/measures/component`, `api/hotspots/search`, `api/components/show` y `api/qualitygates/get_by_project`. Por ello `ncloc`, duplicación global y Security Hotspots agregados se consultan desde el panel web.

---

## 3. Diagnóstico humano previo

Antes de lanzar la refactorización de cierre en S9, el equipo revisó la línea base S8 y clasificó el inventario de incidencias:

1. **Separación de ruido frente a deuda estructural:** `950` de los `1152` code smells (`82,5 %`) correspondían a reglas de estilo/cabecera del perfil `Software&Solutions` (`java:S1106`: `311`, `java:S1120`: `303`, `java:S2698`: `171`, `java:S3578`: `133`, `java:S1451`: `32`). Formatear masivamente todo el proyecto no aportaba fiabilidad ni mantenibilidad real.
2. **Priorización de `#71` (intervención quirúrgica):**
   - `SecurityConfig` (`java:S1192`: literal `"/login"` repetido) — ya abordada en `develop` (`865b921`, PR `#72`).
   - `PropertyService.registerProperty` (`java:S1541`, `CC=13`) — ya abordada en `develop` (`5aacc9b`, PR `#72`).
   - `PropertyService.search` (`java:S1541` `CC=20`, `java:S3776` `CogC=21`, `java:S1142` `8` returns, `java:S126`) — principal foco estructural aún abierto en el núcleo de búsqueda y protegido por `PropertyServiceTest` y `HomeControllerTest`.
3. **Diferimiento justificado:** no tocar `ReviewService.addReview`, `UserService.registerUser`, `HomeController.search`, el módulo de Pagos (`#20`, pendiente de tests en `#69`) ni los getters duplicados de `Property` dentro del mismo cambio para mantener el diff acotado y revisable.

---

## 4. Análisis agéntico (`Skill: Software quality analysis`) y comparación humano–agente

Se aplicó el procedimiento **`### Skill: Software quality analysis`** definido en `AGENTS.md`: lectura previa de `QUALITY_PLAN.md`, inspección de reglas y código afectado, evaluación del impacto real, relación con los objetivos de calidad y deuda técnica, propuesta de alternativas y riesgos de regresión, y espera de aprobación humana antes de editar.

| Aspecto | Diagnóstico humano previo | Análisis del agente (S8–S9) | Decisión final del equipo |
|---|---|---|---|
| Ruido de estilo (`950` smells en S8) | Descartar formateo masivo por bajo valor funcional | Confirmó el peso exacto (`82,5 %`) y recomendó posponerlo | **Acordado:** posponer reglas de estilo; en S9 el propio servidor desactivó esas reglas (`639 → 604`) |
| `PropertyService.search` | Método más complejo del núcleo de búsqueda | Identificó `CC=20`, `CogC=21`, `8` returns y `if/else if` sin `else`; propuso extraer `validateSearchFilters`, `validateDates` y `validateNumericFilters` preservando orden y mensajes exactos | **Aprobado:** refactorización perfectiva sin cambiar firmas ni contratos |
| `java:S107` (8–9 parámetros en `search`) | Coste alto si se cambia la firma pública | Desaconsejó introducir un DTO en este hito por impacto en controladores y tests | **Aceptado:** mantener firmas; deuda documentada para futura evolución |
| `java:S109` (`5.0` en `PropertyService.java:181`) | No era prioritaria en S8 | Detectada tras el reescaneo S9 como nueva violación en `validateNumericFilters` (por movimiento de línea) junto a `3× java:S5976` en tests | **Documentado honestamente** en el plan de calidad sin maquillar el Quality Gate |
| Interpretación de la caída `1152 → 95` | Posible confusión si solo se mira el total | Atribuyó explícitamente la mayor parte de la reducción al cambio del perfil `Software&Solutions` en el servidor (`2026-12-22T09:32:43+0000`) | **Aprobado:** reflejar tanto el impacto real de `#71` como el cambio externo del perfil |

---

## 5. Plan aprobado y cambios realizados (`#71`)

### Intervenciones acumuladas en `develop` (PR `#72`)
- **`865b921`** — `SecurityConfig.java`: extracción de la constante `private static final String LOGIN_URL = "/login";` (`java:S1192`).
- **`5aacc9b`** — `PropertyService.java`: refactor de `registerProperty` extrayendo `validatePropertyForRegistration`, `synchronizeSearchAttributes` y `shouldCopy` (`java:S1541`).

### Intervención de cierre en S9 (`8ae953a`)
- **Archivo modificado:** `src/main/java/es/uclm/rental_platform/service/PropertyService.java` (`+49 / -30` líneas).
- **Cambios aplicados en `search(...)`:**
  - Sustitución del bloque inline de validaciones por llamada a `validateSearchFilters(checkin, checkout, guests, maxPrice, minRating, minReviews)`.
  - Extracción de `validateDates(LocalDate checkin, LocalDate checkout)` eliminando la comprobación duplicada de `checkin.isBefore(LocalDate.now())` y el literal duplicado `"La fecha de llegada no puede ser anterior a hoy."`.
  - Extracción de `validateNumericFilters(Integer guests, Double maxPrice, Double minRating, Integer minReviews)` con rama `else` explícita (`java:S126`) y retorno único (`java:S1142`), manteniendo exactamente las mismas condiciones, orden de precedencia y mensajes en español.
- **Restricciones respetadas:** sin cambios de firma pública, sin cambios en controladores ni repositorios, sin eliminación ni debilitamiento de tests.

---

## 6. Verificación de regresión (`clean verify`, Surefire y JaCoCo)

Comando ejecutado tras el refactor `8ae953a`:

```powershell
.\mvnw.cmd clean verify
```

- **Resultado Maven:** `BUILD SUCCESS` (`24.383 s`).
- **Surefire:** **262 pruebas ejecutadas** en **17 clases** (`0` fallos, `0` errores, `0` omitidos).
- **JaCoCo `0.8.14` (`34` clases en `develop`):**
  - **Global:** `70,3 %` instrucciones (`2662/3785`), `57,4 %` ramas (`252/439`), `69,8 %` líneas (`625/895`), `69,1 %` métodos (`172/249`).
  - **`PropertyService`:** `83,1 %` instrucciones (`285/343`), `93,2 %` ramas (`69/74`), `87,3 %` líneas (`62/71`), `82,4 %` métodos (`14/17`).
  - **Por paquete (instrucciones / ramas):**
    - `es.uclm.rental_platform.service`: `74,3 %` (`1060/1427`) / `73,8 %` (`175/237`)
    - `es.uclm.rental_platform.web`: `64,2 %` (`749/1167`) / `35,8 %` (`48/134`)
    - `es.uclm.rental_platform.domain`: `64,6 %` (`572/885`) / `42,6 %` (`29/68`)
    - `es.uclm.rental_platform.persistence`: `87,5 %` (`84/96`)
    - `es.uclm.rental_platform.security`: `100,0 %` (`162/162`)
    - `es.uclm.rental_platform.service.exception`: `80,0 %` (`32/40`)
    - `es.uclm.rental_platform`: `37,5 %` (`3/8`)
- **Interpretación:** aunque el porcentaje global baja respecto a S8 (`82,8 %` → `70,3 %`), las instrucciones cubiertas **aumentan** (`2427 → 2662`) y las ramas cubiertas **aumentan** (`215 → 252`). El descenso porcentual se debe exclusivamente a las `7` clases nuevas del módulo de Pagos (`#20`) integradas en `develop` sin suite de pruebas aún (`#69`).

---

## 7. Comparación SonarQube antes/después (S8 → S9)

Comando ejecutado (con `$env:SONAR_TOKEN` en variable de entorno de usuario):

```powershell
.\mvnw.cmd clean verify sonar:sonar
```

- **Analysis ID / Task ID S9:** `5866c8fe-215e-4e91-850e-44416939277b` / `9b0dee3d-d2fe-46e5-a87c-a749dd627911` (`status: SUCCESS`, `0` warnings, `executedAt: 2026-12-22T11:58:21+0000`, `submitterLogin: grupo08`).
- **Nota de comparabilidad:** además de los cambios de `#71`, en S9 cambian la rama base (`develop` con `#20` Pagos y tests `#59–#63`) y el Quality Profile del servidor (`Software&Solutions`: `639 → 604` reglas activas el `2026-12-22T09:32:43+0000`).

| Métrica | S8 (`2026-12-17`, `main`) | S9 (`2026-12-22`, `develop` + `8ae953a`) | Variación / Causa |
|---|---|---|---|
| Quality Profile (Java) | `Software&Solutions` (`639` reglas) | `Software&Solutions` (`604` reglas) | `-35` reglas activas en el servidor |
| Quality Gate | `OK` (`PASS`) | `ERROR` | Falla únicamente `new_violations: 4 > 0` (ver detalle abajo) |
| Bugs / Vulnerabilidades | `0 / 0` | `0 / 0` | Sin regresiones |
| Code Smells (totales) | `1152` (`3572 min`) | `95` (`945 min`) | `-1057` (`-2627 min`), principalmente por actualización de perfil |
| Severidades clásicas (`BLOCKER / CRITICAL / MAJOR / MINOR / INFO`) | `33 / 15 / 105 / 967 / 32` | `1 / 17 / 55 / 22 / 0` | `CRITICAL` `+2` por entrada de `PaymentController`/`PaymentService` (`#20`) |
| Severidades CCT (`HIGH / MEDIUM / LOW`) | `49 / 104 / 999` | `18 / 55 / 22` | Reducción coherente con reglas de estilo retiradas |
| `PropertyService.search` | `CC=20`, `CogC=21`, `8` returns (`S1541`, `S3776`, `S1142`, `S126`) | `0` incidencias de complejidad (`1× java:S109` en `181`) | **Resuelto por `8ae953a`** |
| `PropertyService.registerProperty` | `CC=13` (`java:S1541`) | `0` incidencias | **Resuelto por `5aacc9b` (PR `#72`)** |
| `SecurityConfig` | `java:S1192` (`"/login"`) | `0` incidencias | **Resuelto por `865b921` (PR `#72`)** |
| Tests Surefire | `138/138` (`17` clases) | `262/262` (`17` clases) | `+124` pruebas |
| JaCoCo (instr. / ramas) | `82,8 %` / `63,6 %` | `70,3 %` / `57,4 %` | `+235` instr. cubiertas; `-12,5 pp` por `7` clases de Pagos sin tests |

### Desglose real del Quality Gate S9 (`period: PREVIOUS_VERSION` desde `2026-12-17T16:51:34+0000`)

| Condición | Umbral | Valor S9 | Estado |
|---|---|---|---|
| `new_maintainability_rating` | `> 1` | `1` (`A`) | `OK` |
| `new_coverage` | `< 75 %` | `94,7 %` | `OK` |
| `new_duplicated_lines_density` | `> 3 %` | `0,0 %` | `OK` |
| `new_blocker_violations` | `> 0` | `0` | `OK` |
| `new_critical_violations` | `> 0` | `0` | `OK` |
| `new_violations` | `> 0` | **`4`** | **`ERROR`** |

Detalle exacto de las **4 incidencias nuevas** (`inNewCodePeriod=true`, todas `MAJOR`):
1. `java:S109` (`5 min`, `2026-12-22`) — `PropertyService.java:181`: literal mágico `5.0` trasladado desde `search` al helper `validateNumericFilters` en `8ae953a`.
2. `java:S5976` (`10 min`, `2026-12-19`) — `UserServiceTest.java:330`: 6 tests candidatos a `@ParameterizedTest` (`#62`).
3. `java:S5976` (`10 min`, `2026-12-19`) — `UserServiceTest.java:476`: 5 tests candidatos a `@ParameterizedTest` (`#62`).
4. `java:S5976` (`10 min`, `2026-12-18`) — `PropertyServiceTest.java:268`: 6 tests candidatos a `@ParameterizedTest` (`#60`).

### Deuda estructural pendiente (de los `95` smells abiertos en S9)
- **Complejidad (`6× java:S1541`, `3× java:S3776`):** `ReviewService.addReview` (`CC=16`, `CogC=16`), `UserService.registerUser` (`CC=14`), `HomeController.search` (`CC=15`), `PaymentController.showPaymentForm` (`CC=19`, `CogC=27`), `PaymentService.validateMethodFieldsAndBuildReference` (`CC=15`, `CogC=18`), `PaymentService.processPayment` (`CC=13`).
- **Literales duplicados (`5× java:S1192`):** `PropertyController:38` (`"loggedUser"`), `WishlistController:48` (`"redirect:/login"`), `BookingController:62` (`"redirect:/login"`), `BookingController:67` (`"error"`), `PaymentController:83` (`"holderName"`).
- **Otros destacados:** `java:S109` (`26`), `java:S107` (`9`), `java:S1228` (`8`), `java:S2208` (`3`), `java:S4144`/`S2047`/`S1448` en `Property`, `java:S2699` (`1`, `RentalPlatformApplicationTests:10`), y la ausencia de logs SLF4J (`java:S1166` en S8, ya desactivada en el perfil del servidor pero aún válida como mejora real).

---

## 8. Conclusión, checklist de cierre y resumen para defensa

### Conclusión
La refactorización perfectiva sobre `#71` (`SecurityConfig`, `PropertyService.registerProperty` y `PropertyService.search`) cumplió exactamente su objetivo: eliminó todas las incidencias objetivo de complejidad y literales duplicados en esos tres puntos, mantuvo intacto el comportamiento funcional con **`262/262` pruebas en verde** y `93,2 %` de cobertura de ramas en `PropertyService`, y permitió obtener una lectura honesta y trazable de SonarQube diferenciando entre mejora propia, cambio externo de perfil (`639 → 604` reglas) y deuda pendiente de `develop` (`#20` Pagos y `new_violations` en el Quality Gate).

### Checklist de cierre del Hito 3
- [x] Línea base SonarQube S8 registrada y priorizada (`docs/quality/QUALITY_PLAN.md` `v1.0`).
- [x] Skill `### Skill: Software quality analysis` incorporada en `AGENTS.md` y aplicada en S9.
- [x] Refactorización acotada de `PropertyService.search` (`8ae953a`) sumada a `865b921` y `5aacc9b` (`#71`).
- [x] Verificación completa de regresión (`.\mvnw.cmd clean verify`, `262/262`, `BUILD SUCCESS`).
- [x] Nuevo análisis SonarQube S9 ejecutado (`ANALYSIS SUCCESSFUL`, `Task ID: 9b0dee3d-d2fe-46e5-a87c-a749dd627911`) y resultados reales contrastados.
- [x] Comparación antes/después actualizada en `docs/quality/QUALITY_PLAN.md` (`v1.1`).
- [x] Ficha `docs/ai/AI-03-hito-mantenimiento-calidad.md` completada y enlazada en `AI_USAGE.md`.

### Resumen breve para defensa
- **Qué problema real se abordó:** excesiva complejidad ciclomática y cognitiva en `PropertyService.search` (`CC=20`, `CogC=21`, `8` returns) y `registerProperty` (`CC=13`), además del literal duplicado `"/login"` en `SecurityConfig` (`#71`).
- **Qué cambió en el proyecto y qué no:** `0` incidencias de complejidad restantes en `PropertyService` y `0` incidencias en `SecurityConfig`, sin tocar contratos ni debilitar pruebas (`262/262` en verde). La caída global `1152 → 95` smells se explica principalmente por la actualización del perfil `Software&Solutions` en servidor (`639 → 604` reglas), no por el refactor.
- **Qué queda honestamente pendiente:** Quality Gate en `ERROR` por `4` incidencias `MAJOR` nuevas (`1× java:S109` en `PropertyService.java:181` y `3× java:S5976` en tests), tests del módulo de Pagos (`#69`) y refactors de complejidad en `ReviewService`, `UserService`, `HomeController` y `Payment*`.
