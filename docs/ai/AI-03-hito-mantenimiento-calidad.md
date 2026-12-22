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
  - Daira Lucía García Méndez
  - Adrián Rafael de la Cruz de la Rosa
  - Alberto López Alcázar
  - Daniel Fernández Palacios
- **Repositorio:** `pabloAlvarez8/ISO2-Lab-26-27`
- **Issues / referencias relacionadas:** `#71` (PR `#72` y PR `#74` en `develop`), `#69` (PR `#73`, suite de Pagos), `#67` (PR `#75`, cierre final SonarQube, ADR-002/seguridad y documentación), `docs/quality/QUALITY_PLAN.md` (`v1.0 → v1.3`)
- **Base analizada en S8:** `main` (`b02dee1`) / `chore/sonar-quality-baseline` (`c5ee0f6`) — `2026-12-17`
- **Base analizada en S9 (intermedia):** `develop` (`dd45b4e`) / `refactor/hito3-property-search-and-sonar` (`8ae953a`) — `2026-12-22`
- **Base analizada en S9 (cierre final):** `chore/67-final-sonar-and-docs` (`d67a640`, integrando PR `#73` y PR `#74`) — `2026-12-22`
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
| `java:S109` (`5.0` en `PropertyService.java:181`) y `java:S5976` en tests | No eran prioritarias en S8 | Detectadas tras la pasada intermedia S9 como `4` `new_violations` (`1× java:S109`, `3× java:S5976`) que dejaban el Quality Gate en `ERROR` | **Resuelto en `#67` (`61c61a6`, `57c9406`)**: extraída `MAX_RATING` y parametrizados tests, dejando `0` incidencias en código nuevo y Quality Gate `OK` |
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

### Intervención de cierre en S9 (`#69` y `#67`, PR `#73` y PR `#75`)
- **Suite de Pagos (`#69`, PR `#73`):** incorporación de `PaymentRepositoryTest` (`10`), `PaymentServiceTest` y `PaymentControllerTest`, cubriendo el módulo `#20` (`FP-06`).
- **Resolución de código nuevo en SonarQube (`#67`):**
  - **`61c61a6`** — `PropertyService.java`: extracción de la constante `MAX_RATING` (`java:S109`).
  - **`57c9406`** — `UserServiceTest.java` y `PropertyServiceTest.java`: parametrización con `@ParameterizedTest` de los grupos repetitivos (`java:S5976`), manteniendo todos los casos y aserciones.
- **Correcciones de arquitectura ADR-002 y seguridad (`#67`):**
  - **`a2c5829`** — `WishlistController.java`: eliminación de acceso directo a `UserRepository`, delegando la resolución del usuario en `UserService`.
  - **`e86fcf5`** — `PaymentController.java` y `PaymentService.java`: extracción de la lógica de preparación del formulario de pago y valores por defecto a `PaymentService.preparePaymentForm(...)` (`PaymentFormData`), eliminando acceso a repositorios y complejidad en el controlador web.
  - **`d67a640`** — `SecurityConfig.java`: exigencia de autenticación en `/pagos/**`, con verificación añadida en `SecurityConfigTest` y `PaymentControllerTest`.

---

## 6. Verificación de regresión (`clean verify`, Surefire y JaCoCo)

Comando ejecutado en el cierre final S9 (`d67a640`):

```powershell
.\mvnw.cmd clean verify
```

- **Resultado Maven:** `BUILD SUCCESS`.
- **Surefire:** **342 pruebas ejecutadas** en **20 clases** (`0` fallos, `0` errores, `0` omitidos; evolución: `138` en S8 → `262` en S9 intermedia → `342` en S9 final).
- **JaCoCo `0.8.14` (`35` clases en cierre final S9):**
  - **Global:** `89,0 %` (`89,05 %`) instrucciones (`3406/3825`), `79,8 %` (`79,81 %`) ramas (`344/431`), `88,5 %` (`88,49 %`) líneas (`792/895`), `85,1 %` (`85,10 %`) métodos (`217/255`).
  - **Por paquete (instrucciones / ramas / líneas):**
    - `es.uclm.rental_platform.service`: `95,5 %` (`1501/1571`) / `96,9 %` (`251/259`) / `96,3 %` (`316/328`)
    - `es.uclm.rental_platform.web`: `87,4 %` (`940/1076`) / `59,6 %` (`62/104`) / `88,2 %` (`217/246`)
    - `es.uclm.rental_platform.domain`: `77,9 %` (`689/885`) / `45,6 %` (`31/68`) / `77,2 %` (`193/250`)
    - `es.uclm.rental_platform.persistence`: `87,5 %` (`84/96`) / — / `88,5 %` (`23/26`)
    - `es.uclm.rental_platform.security`: `100,0 %` (`149/149`) / — / `100,0 %` (`22/22`)
    - `es.uclm.rental_platform.service.exception`: `100,0 %` (`40/40`) / — / `100,0 %` (`20/20`)
    - `es.uclm.rental_platform`: `37,5 %` (`3/8`) / — / `33,3 %` (`1/3`)
- **Interpretación:** en la pasada intermedia S9 (`8ae953a`) la cobertura global descendió temporalmente al `70,3 %` de instrucciones por la presencia de `7` clases del módulo de Pagos (`#20`) sin tests en `develop`. Tras integrar la suite de Pagos (`#69`, PR `#73`) y los refactors ADR-002/seguridad (`#67`), la cobertura sube a **`89,0 %` de instrucciones** y **`79,8 %` de ramas**, superando ampliamente la línea base S8 (`82,8 %` / `63,6 %`).

---

## 7. Comparación SonarQube antes/después (S8 → S9)

Comando ejecutado (con `$env:SONAR_TOKEN` en variable de entorno de usuario):

```powershell
.\mvnw.cmd clean verify sonar:sonar -Dsonar.scm.disabled=true
```

- **Analysis ID / Task ID S9 intermedia (`8ae953a`):** `5866c8fe-215e-4e91-850e-44416939277b` / `9b0dee3d-d2fe-46e5-a87c-a749dd627911` (`status: SUCCESS`, `2026-12-22T11:58:21+0000`).
- **Analysis ID / Task ID S9 final (`d67a640`):** `c7007f3f-45db-4e40-a6fe-8aaf9ab02bce` / `c5654462-882f-416d-aece-701c25b3c6e2` (`status: SUCCESS`, `executedAt: 2026-12-22T12:49:04+0000`).
- **Nota de comparabilidad:** además de los cambios de `#71`, `#69` y `#67`, en S9 cambian la rama base (`develop` con `#20` Pagos y tests `#59–#63`, `#69`) y el Quality Profile del servidor (`Software&Solutions`: `639 → 604` reglas activas el `2026-12-22T09:32:43+0000`).

| Métrica | S8 (`2026-12-17`, `main`) | S9 intermedia (`develop` + `8ae953a`) | S9 final (`2026-12-22`, `d67a640`) | Variación / Causa |
|---|---|---|---|---|
| Quality Profile (Java) | `Software&Solutions` (`639` reglas) | `Software&Solutions` (`604` reglas) | `Software&Solutions` (`604` reglas) | `-35` reglas activas en el servidor frente a S8 |
| Quality Gate | `OK` (`PASS`) | `ERROR` (`new_violations: 4 > 0`) | **`OK` (`over-compliant`)** | **6/6 condiciones en verde** tras resolver `#67` |
| Incidencias en código nuevo | — | `4` (`1× S109`, `3× S5976`) | **`0`** | Resueltas en `61c61a6` y `57c9406` |
| Bugs / Vulnerabilidades | `0 / 0` | `0 / 0` | **`0 / 0`** | Sin regresiones |
| Code Smells (totales) | `1152` (`3572 min`) | `95` (`945 min`) | **`85` (`851 min` / `14 h 11 min`)** | `-10` smells (`-94 min`) frente a S9 intermedia; caída frente a S8 debida principalmente al cambio de perfil |
| Severidades clásicas (`BLOCKER / CRITICAL / MAJOR / MINOR / INFO`) | `33 / 15 / 105 / 967 / 32` | `1 / 17 / 55 / 22 / 0` | **`1 / 14 / 48 / 22 / 0`** | `-3 CRITICAL` y `-7 MAJOR` frente a S9 intermedia |
| `PropertyService.search` | `CC=20`, `CogC=21`, `8` returns (`S1541`, `S3776`, `S1142`, `S126`) | `0` complejidad (`1× java:S109` en `181`) | **`0` incidencias** | Resuelto por `8ae953a` y `61c61a6` |
| `PropertyService.registerProperty` | `CC=13` (`java:S1541`) | `0` incidencias | **`0` incidencias** | Resuelto por `5aacc9b` (PR `#72`) |
| `SecurityConfig` | `java:S1192` (`"/login"`) | `0` incidencias | **`0` incidencias** | Resuelto por `865b921` (PR `#72`) + `/pagos/**` protegido (`d67a640`) |
| Tests Surefire | `138/138` (`17` clases) | `262/262` (`17` clases) | **`342/342` (`20` clases)** | `+80` pruebas frente a S9 intermedia (`+204` frente a S8) |
| JaCoCo (instr. / ramas / líneas) | `82,8 %` / `63,6 %` / `83,3 %` | `70,3 %` / `57,4 %` / `69,8 %` | **`89,0 %` / `79,8 %` / `88,5 %`** | Recuperación y mejora tras `#69` (PR `#73`) y `#67` |

### Desglose real del Quality Gate S9 final (`period: PREVIOUS_VERSION` desde `2026-12-17T16:51:34+0000`)

| Condición | Umbral | S9 intermedia (`8ae953a`) | S9 final (`d67a640`) | Estado final |
|---|---|---|---|---|
| `new_maintainability_rating` | `> 1` | `1` (`A`) | `1` (`A`) | `OK` |
| `new_coverage` | `< 75 %` | `94,7 %` | **`96,6 %`** | `OK` |
| `new_duplicated_lines_density` | `> 3 %` | `0,0 %` | **`0,0 %`** | `OK` |
| `new_blocker_violations` | `> 0` | `0` | **`0`** | `OK` |
| `new_critical_violations` | `> 0` | `0` | **`0`** | `OK` |
| `new_violations` | `> 0` | `4` (`ERROR`) | **`0`** | **`OK`** |

### Deuda estructural pendiente (de los `85` smells abiertos en S9 final)
- **Complejidad:** `ReviewService.addReview` (`CC=16`, `CogC=16`), `UserService.registerUser` (`CC=14`), `HomeController.search` (`CC=15`), `PaymentService.validateMethodFieldsAndBuildReference` (`CC=15`, `CogC=18`), `PaymentService.processPayment` (`CC=13`). (La complejidad de `PaymentController.showPaymentForm` quedó mitigada al delegar la preparación del formulario a `PaymentService.preparePaymentForm` en `e86fcf5`).
- **Literales duplicados y limpieza acotada:** `java:S1192` en controladores, `java:S109` residuales fuera de código nuevo, `java:S107`, `java:S1228`, `java:S2208`, `java:S4144`/`S2047`/`S1448` en `Property`, `java:S2699` (`RentalPlatformApplicationTests:10`), y registro de excepciones con SLF4J en controladores.

---

## 8. Conclusión, checklist de cierre y resumen para defensa

### Conclusión
El ciclo completo de mantenimiento S9 (`#71`, `#69` y `#67`) cumplió todos los objetivos del Hito 3: eliminó las incidencias de complejidad y literales en `PropertyService` y `SecurityConfig`, incorporó la suite completa de Pagos (PR `#73`), corrigió incumplimientos de ADR-002 y seguridad en `WishlistController`, `PaymentController` y `SecurityConfig`, y alcanzó **Quality Gate `OK`** en SonarQube con **`0` incidencias en código nuevo**, **`96,6 %` de cobertura en código nuevo**, **`0,0 %` de duplicación**, **`0` bugs**, **`0` vulnerabilidades**, **`342/342` pruebas en verde** en **`20` clases** y **`89,0 %` de cobertura global de instrucciones** (`79,8 %` ramas) en JaCoCo `0.8.14`.

### Checklist de cierre del Hito 3
- [x] Línea base SonarQube S8 registrada y priorizada (`docs/quality/QUALITY_PLAN.md` `v1.0`).
- [x] Skill `### Skill: Software quality analysis` incorporada en `AGENTS.md` y aplicada en S9.
- [x] Refactorización acotada de `#71` (`865b921`, `5aacc9b`, `8ae953a`), integración de pruebas de Pagos `#69` (PR `#73`) y correcciones finales de `#67` (`61c61a6`, `57c9406`, `a2c5829`, `e86fcf5`, `d67a640`).
- [x] Verificación completa de regresión (`.\mvnw.cmd clean verify`, `342/342` en `20` clases, `BUILD SUCCESS`, JaCoCo `89,0 %` instr. / `79,8 %` ramas).
- [x] Reanálisis final SonarQube S9 ejecutado (`ANALYSIS SUCCESSFUL`, Analysis ID `c7007f3f-45db-4e40-a6fe-8aaf9ab02bce`, Task ID `c5654462-882f-416d-aece-701c25b3c6e2`, **Quality Gate `OK`**).
- [x] Comparación antes/después actualizada en `docs/quality/QUALITY_PLAN.md` (`v1.3`).
- [x] Ficha `docs/ai/AI-03-hito-mantenimiento-calidad.md` completada y enlazada en `AI_USAGE.md`.

### Resumen breve para defensa
- **Qué problema real se abordó:** excesiva complejidad ciclomática y cognitiva en `PropertyService.search` (`CC=20`, `CogC=21`, `8` returns) y `registerProperty` (`CC=13`), literal duplicado `"/login"` en `SecurityConfig` (`#71`), cobertura pendiente del módulo de Pagos (`#69`), `4` incidencias en código nuevo (`java:S109` y `java:S5976`), incumplimientos ADR-002 en `WishlistController`/`PaymentController` y autenticación faltante en `/pagos/**` (`#67`).
- **Qué cambió en el proyecto y qué no:** `0` incidencias en `PropertyService.search`, `registerProperty` y `SecurityConfig`, **Quality Gate `OK`** (`0` incidencias en código nuevo, `96,6 %` cobertura nueva, `0,0 %` duplicación), **`342/342` tests en verde** y `89,0 %` de cobertura global en JaCoCo. La caída global `1152 → 85` smells se explica diferenciando la actualización del perfil `Software&Solutions` en servidor (`639 → 604` reglas) de las mejoras propias (`95 → 85` smells en S9).
- **Qué queda honestamente pendiente:** integración final de `develop` en `main` tras la PR `#75` y deuda estructural acotada (`85` smells, `851 min`) en `ReviewService`, `UserService`, `HomeController`, `PaymentService` y limpieza menor de constantes/imports.
