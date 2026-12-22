# AI-02 — Hito 2 · Pruebas y verificación automatizada

> **Ingeniería del Software II · Laboratorio 2026-2027**
>
> Esta ficha documenta la ejecución y cierre del **Hito 2 de IA agéntica** (sesiones S6 y S7).
>
> El objetivo es dejar evidencia revisable de cómo el equipo utilizó asistencia agéntica para diseñar y ampliar pruebas automatizadas JUnit 5, qué carencias detectó y corrigió la revisión humana, la validación mediante defecto deliberado (`verde → rojo → verde`) y la interpretación de los informes de Maven/Surefire y JaCoCo.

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
- **Issues / historias relacionadas:** `#19`, `#22`, `#23`, `#44` (y cobertura integrada de `#17`, `#31`, `#45` y `Wishlist`)
- **Rama / commit verificado:** `main` (`b02dee1`)
- **Fecha de cierre:** `2026-12-15`
- **Responsable principal del Hito 2:** Adrián Rafael de la Cruz de la Rosa

---

## 2. Alcance y criterio protegido

### Objetivo

Consolidar una cadena de verificación reproducible desde terminal (`.\mvnw.cmd clean verify`) con informes de Maven Surefire y cobertura JaCoCo, protegiendo las reglas de negocio críticas y los flujos funcionales de la plataforma sin debilitar aserciones ni perseguir porcentajes artificiales.

### Criterios prioritarios protegidos

- **Búsqueda y disponibilidad temporal (`#19`, `#44`):** `checkout` debe ser estrictamente posterior a `checkin`, `checkin` no puede ser anterior a hoy y los inmuebles con reservas `CONFIRMED` solapadas quedan excluidos, permitiendo reservas adyacentes (`searchCheckIn == booking.checkOut`) o `CANCELLED`.
- **Alta y validación de inmuebles (`#23`):** Rechazo de nulos, direcciones duplicadas (`IllegalStateException`), precio negativo o capacidad `<= 0` (`IllegalArgumentException`), y acceso restringido al rol `LANDLORD`.
- **Reseñas y valoraciones (`#22`):** Puntuación válida en `[0.5, 5.0]` en múltiplos de `0.5`, comentarios de longitud controlada (`1..1000`) y recálculo atómico de `rating` y `reviewCount` en `Property`.
- **Seguridad, reservas y favoritos (`#17`, `#31`, `#45`, `Wishlist`):** Validación de registro/login con BCrypt y CSRF, prevención de solapamiento y cancelación autorizada en reservas, restricción única `(user_id, property_id)` y protección frente a redirecciones externas en `/favoritos`.

---

## 3. Propuesta de pruebas por IA y revisión crítica humana

### Propuesta inicial del agente

- Configuración de `jacoco-maven-plugin` en `pom.xml` con objetivos `prepare-agent` y `report` en la fase `verify`.
- Generación de suites de prueba por capas arquitectónicas:
  - Repositorios JPA (`@DataJpaTest`): `PropertyRepositoryTest`, `ReviewRepositoryTest` (además de `UserRepositoryTest`, `BookingRepositoryTest`, `WishlistRepositoryTest`).
  - Servicios con Mockito (`@ExtendWith(MockitoExtension.class)`): `PropertyServiceTest`, `ReviewServiceTest` (además de `UserServiceTest`, `BookingServiceTest`, `WishlistServiceTest`).
  - Controladores web (`@WebMvcTest` / `@SpringBootTest`): `PropertyControllerTest`, `HomeControllerTest` (además de `AuthControllerTest`, `BookingControllerTest`, `WishlistControllerTest`, `SecurityConfigTest`).

### Carencias detectadas por revisión humana

| Carencia / incidencia detectada | Causa | Mejora humana aplicada |
|---|---|---|
| Límite de igualdad temporal (`checkin == checkout`) | Las pruebas iniciales de búsqueda cubrían fechas anteriores, pero era imprescindible asegurar la frontera `checkin == checkout` sin consultar al repositorio. | Se verificó `PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError` con `assertTrue(result.hasError())` y `verifyNoInteractions(propertyRepository)`. |
| Fallo de ByteBuddy/Mockito en JDK 25 | El *self-attach* de ByteBuddy fallaba en entorno Windows con JDK 25 y ruta de usuario acentuada (`Adrián`). | Se incorporó `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker` con `mock-maker-subclass`. |
| Incompatibilidad de JaCoCo `0.8.12` con classfiles de JDK 25 | La versión `0.8.12` propuesta inicialmente fallaba al instrumentar bytecode de JDK 25. | El equipo actualizó `jacoco-maven-plugin` a la versión `0.8.14` en `pom.xml`. |
| Traza de cambios y alcance de producción | Riesgo de mezclar tests con refactors no aprobados o debilitar aserciones. | Separación en commits incrementales y auditoría humana del `diff` confirmando código de producción intacto y aserciones significativas. |

---

## 4. Evidencia del defecto deliberado — S6 (`verde → rojo → verde`)

Para comprobar que las pruebas detectan realmente regresiones en las reglas de negocio que dicen proteger, se ejecutó el ciclo controlado `verde → rojo → verde` sobre el criterio de frontera temporal en la búsqueda (`#19`).

### Configuración del experimento

- **Archivo de producción modificado temporalmente:** `src/main/java/es/uclm/rental_platform/service/PropertyService.java` (línea 113)
- **Prueba seleccionada (sin modificar):** `PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError` (`src/test/java/es/uclm/rental_platform/service/PropertyServiceTest.java`, líneas 125–132), que verifica `checkin == checkout` (`LocalDate.now().plusDays(5)`).
- **Comando ejecutado:**
  ```powershell
  .\mvnw.cmd test -Dtest=PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError
  ```

### Ejecución paso a paso

1. **Estado inicial (`verde`):**
   - Condición en `PropertyService.java:113`: `if (!checkout.isAfter(checkin))`
   - Resultado: `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` — `BUILD SUCCESS`.

2. **Introducción del defecto deliberado (`rojo`):**
   - Cambio temporal en `PropertyService.java:113`: sustituir `!checkout.isAfter(checkin)` por `checkout.isBefore(checkin)` (relajación de la condición para aceptar por error `checkin == checkout`).
   - Extracto real de la salida de Maven/Surefire (código de salida `1`):
     ```text
     [INFO] Running es.uclm.rental_platform.service.PropertyServiceTest
     [ERROR] Tests run: 1, Failures: 1, Errors: 0, Skipped: 0, Time elapsed: 1.410 s <<< FAILURE! -- in es.uclm.rental_platform.service.PropertyServiceTest
     [ERROR] es.uclm.rental_platform.service.PropertyServiceTest.search_WhenCheckOutNotAfterCheckIn_ReturnsError -- Time elapsed: 1.327 s <<< FAILURE!
     org.opentest4j.AssertionFailedError: expected: <true> but was: <false>
     	at es.uclm.rental_platform.service.PropertyServiceTest.search_WhenCheckOutNotAfterCheckIn_ReturnsError(PropertyServiceTest.java:130)
     [ERROR] Failures:
     [ERROR]   PropertyServiceTest.search_WhenCheckOutNotAfterCheckIn_ReturnsError:130 expected: <true> but was: <false>
     [ERROR] Tests run: 1, Failures: 1, Errors: 0, Skipped: 0
     [INFO] BUILD FAILURE
     ```

3. **Restauración y verificación (`verde`):**
   - Se restauró exactamente `if (!checkout.isAfter(checkin))` en `PropertyService.java:113`.
   - Re-ejecución del test individual: `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` — `BUILD SUCCESS`.
   - Verificación completa posterior: `.\mvnw.cmd clean verify` con `138/138` pruebas en verde.

---

## 5. Verificación Maven, Surefire y JaCoCo — S7

### Ejecución reproducible en `main` (`b02dee1`)

```powershell
.\mvnw.cmd clean verify
```

- **Fecha:** `2026-12-15`
- **Resultado Surefire:** `BUILD SUCCESS` — **138 tests ejecutados** en **17 clases de test**, `0` fallos, `0` errores, `0` omitidos.
- **Informes generados:**
  - Surefire: `target/surefire-reports/`
  - JaCoCo HTML y XML: `target/site/jacoco/index.html` y `target/site/jacoco/jacoco.xml` (JaCoCo `0.8.14`)

### Métricas JaCoCo medidas

- **Global:**
  - Instrucciones: **82,8 %** (`2427` cubiertas / `504` perdidas)
  - Ramas: **63,6 %** (`215` cubiertas / `123` perdidas)
  - Líneas: **83,3 %** (`573` cubiertas / `115` perdidas)
  - Clases: **27 / 27** ejercitadas
- **Desglose por paquete (instrucciones / ramas):**
  - `es.uclm.rental_platform.service`: **88,5 %** / **79,7 %**
  - `es.uclm.rental_platform.web`: **84,4 %** / **53,3 %**
  - `es.uclm.rental_platform.domain`: **67,6 %** / **33,3 %**
  - `es.uclm.rental_platform.persistence`: **87,5 %**
  - `es.uclm.rental_platform.security`: **100,0 %**
  - `es.uclm.rental_platform.service.exception`: **100,0 %**
  - `es.uclm.rental_platform` (`RentalPlatformApplication`): **37,5 %**

### Interpretación y decisiones tomadas

1. **Ramas de compatibilidad en `domain` (`Property`, 33,3 % ramas):** Se mantienen sin pruebas unitarias artificiales porque corresponden a getters/setters defensivos de compatibilidad entre ramas y no contienen reglas críticas nuevas.
2. **Pasarela de pagos (`feat/20-pago`):** Permanece en `develop` sin integrar en `main`; sus pruebas (`FP-06`) quedan justificadamente pendientes hasta su integración o descarte formal.
3. **Nuevas ramas en `UserService` (`10` ramas perdidas):** Tras los últimos commits en `main` que añadieron validación estricta de roles (`TENANT`/`LANDLORD`) y `findByEmail`, dichas ramas secundarias quedan registradas como pendiente menor en `docs/testing/TEST_PLAN.md`.

---

## 6. Skill S7 y límites mantenidos

Se aplicó el procedimiento reutilizable **`### Skill: Software verification`** recogido en `AGENTS.md`:

- **Lectura previa:** `docs/testing/TEST_PLAN.md`, código de producción y clases de test afectadas.
- **Evidencia utilizada:** Salidas reales de `.\mvnw.cmd test` y `.\mvnw.cmd clean verify`, `target/surefire-reports/` y `target/site/jacoco/jacoco.csv`.
- **Límites respetados:**
  - Aprobación humana del plan antes de modificar archivos.
  - Ningún test eliminado ni aserción debilitada para forzar verde.
  - Sin persecución ciega de porcentajes de cobertura.
  - Sin cambios residuales en `src/` ni operaciones de escritura en Git por parte del agente.

---

## 7. Checklist de cierre del Hito 2 y resumen para defensa

- [x] `TEST_PLAN.md` actualizado con prioridades, catálogo, casos límite, defecto deliberado y cobertura JaCoCo (`v0.3`).
- [x] Defecto deliberado S6 ejecutado y documentado (`verde → rojo → verde`).
- [x] `.\mvnw.cmd clean verify` reproducible (`138` tests, `0` fallos, `BUILD SUCCESS`).
- [x] Informes Surefire y JaCoCo generados e interpretados con decisiones justificadas.
- [x] Skill de verificación S7 presente en `AGENTS.md`.
- [x] Ficha `docs/ai/AI-02-hito-pruebas-verificacion.md` completada y enlazada en `AI_USAGE.md`.

### Resumen breve para defensa

- **Comportamiento protegido:** Reglas críticas de búsqueda por disponibilidad temporal (`#19`, `#44`), alta/validación de inmuebles (`#23`), reseñas (`#22`), reservas (`#31`, `#45`), seguridad/autenticación (`#17`) y favoritos (`Wishlist`).
- **Qué aportó la IA y qué corrigió el equipo:** Propuso la estructura de pruebas por capas y JaCoCo; el equipo aseguró la frontera estricta `checkin == checkout`, resolvió la compatibilidad con JDK 25 (`mock-maker-subclass` y JaCoCo `0.8.14`), validó el detector de regresiones con el defecto deliberado y mantuvo las decisiones de alcance sin maquillar cobertura.
- **Evidencia reproducible:** `.\mvnw.cmd clean verify` pasa `138/138` pruebas con **82,8 %** de cobertura global de instrucciones en JaCoCo `0.8.14`.
