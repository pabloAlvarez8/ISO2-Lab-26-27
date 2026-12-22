# TEST_PLAN — Plan de Pruebas del Proyecto

> **Ingeniería del Software II · Laboratorio 2026-2027**  
> Este documento recoge la estrategia global de pruebas del proyecto **AlohaRent** (`es.uclm.rental_platform`) y se actualiza progresivamente durante las sesiones S6–S9 y el resto del desarrollo.

---

## 1. Identificación

- **Equipo / empresa:** AlohaRent
- **Repositorio:** `pabloAlvarez8/ISO2-Lab-26-27`
- **Versión del documento:** 0.6
- **Responsable de mantener el plan:** Adrián Rafael de la Cruz de la Rosa (y equipo AlohaRent)
- **Sprint / iteración actual:** Bloque 3 — Suite completa con Pagos (`#69`), mantenimiento S9 (`#71`) y cierre de documentación (`#67`)
- **Última actualización:** 2026-12-22

---

## 2. Estrategia general de pruebas

### Objetivo

Proteger los flujos funcionales críticos y las reglas de negocio de AlohaRent mediante pruebas automatizadas reproducibles con Maven (`./mvnw verify`), priorizando la detección real de defectos frente a la cobertura superficial.

### Prioridades actuales

- Flujos funcionales críticos (registro/login, publicación de inmuebles, búsqueda por disponibilidad, reservas y reseñas).
- Reglas de negocio relevantes (solapamiento de reservas, rangos de fechas, validación de precios/capacidad, validación de valoraciones `0.5`–`5.0`).
- Validaciones, control de acceso (roles y CSRF) y errores controlados.
- Persistencia y consultas JPQL significativas.

### Tipos de prueba utilizados

| Tipo | Cuándo se utiliza | Ejemplos en el proyecto |
|---|---|---|
| Unitaria | Para comprobar reglas de negocio y validaciones en servicios de forma aislada con Mockito | `PropertyServiceTest`, `ReviewServiceTest`, `BookingServiceTest`, `UserServiceTest`, `WishlistServiceTest`, `PaymentServiceTest` |
| Integración / Repositorio | Para comprobar consultas JPQL, restricciones únicas y persistencia JPA en H2 | `PropertyRepositoryTest`, `ReviewRepositoryTest`, `BookingRepositoryTest`, `UserRepositoryTest`, `WishlistRepositoryTest`, `PaymentRepositoryTest` |
| Web / Controlador | Para comprobar rutas HTTP, control de acceso/CSRF, redirecciones y vistas Thymeleaf | `PropertyControllerTest`, `HomeControllerTest`, `AuthControllerTest`, `BookingControllerTest`, `WishlistControllerTest`, `PaymentControllerTest`, `SecurityConfigTest` |

---

## 3. Funcionalidades y comportamientos prioritarios

| ID | Funcionalidad / comportamiento | Issue o requisito relacionado | Motivo de prioridad | Estado de pruebas |
|---|---|---|---|---|
| FP-01 | Registro, login, roles y seguridad CSRF | `#17` | Controla acceso y protección de rutas y contraseñas BCrypt | Cubierto |
| FP-02 | Alta y validación de inmuebles | `#23` | Evita duplicados por dirección, precios negativos o capacidad inválida | Cubierto |
| FP-03 | Búsqueda multicriterio y exclusión por reservas confirmadas | `#19`, `#44` | Regla crítica de negocio para no mostrar inmuebles ocupados en fechas solapadas | Cubierto |
| FP-04 | Creación y cancelación de reservas sin solapamiento | `#31`, `#45` | Protege integridad de fechas, capacidad y permisos de inquilino | Cubierto |
| FP-05 | Publicación de reseñas y recálculo de media en `Property` | `#22` | Garantiza intervalos válidos (`0.5`–`5.0`) y coherencia en filtros por puntuación | Cubierto |
| FP-06 | Pasarela de pagos e historial de transacciones | `#20`, `#69` (PR `#73`) | Protege validaciones de método/tarjeta/Bizum, importes, propiedad de reservas e historial de pagos | Cubierto |
| FP-07 | Lista de deseos / Favoritos | `Wishlist` | Evita duplicados `(user_id, property_id)` y protege redirecciones y CSRF | Cubierto |

---

## 4. Catálogo de casos de prueba

| ID | Funcionalidad | Criterio protegido | Tipo de caso | Entrada / situación | Resultado esperado | Prioridad |
|---|---|---|---|---|---|---|
| CP-01 | Alta de inmueble | No permitir dirección duplicada | Inválido | `Property` con `address` ya existente | Lanza `IllegalStateException` y no persiste | Alta |
| CP-02 | Alta de inmueble | Solo rol `LANDLORD` accede al formulario | Inválido | `GET /inmuebles/alta` como `TENANT` o anónimo | Redirección a `/login` | Alta |
| CP-03 | Búsqueda con fechas | Fecha de salida posterior a entrada | Límite | `checkin == checkout` en `PropertyService.search` | Devuelve `PropertySearchResult.hasError() == true` sin consultar BD | Alta |
| CP-04 | Búsqueda con fechas | Excluir inmueble con reserva `CONFIRMED` solapada | Válido | Reserva `CONFIRMED` `[d+10, d+15)` y búsqueda `[d+12, d+16)` | El inmueble ocupado queda excluido del resultado | Alta |
| CP-05 | Búsqueda con fechas | Permitir reserva adyacente o `CANCELLED` | Límite | Búsqueda con `checkin == bookedCheckOut` | El inmueble se incluye en el resultado | Alta |
| CP-06 | Reseñas | Intervalos de 0.5 estrellas (`0.5` a `5.0`) | Inválido | `rating = 3.3` o `0.0` o `5.5` en `ReviewService.addReview` | Lanza `IllegalArgumentException` sin guardar | Media |
| CP-07 | Reseñas | Recálculo atómico de valoración media | Válido | Añadir reseña `4.5` a inmueble con reseña previa `4.0` | `rating = 4.3` y `reviewCount = 2` guardados en `Property` | Alta |
| CP-08 | Reservas | Prevención de solapamiento y autorización de cancelación | Inválido | Cancelar reserva por usuario distinto al inquilino | Lanza `UnauthorizedBookingActionException` | Alta |
| CP-09 | Favoritos | Evitar duplicado `(user_id, property_id)` en wishlist | Inválido | Guardar `WishlistItem` ya existente para el mismo usuario e inmueble | Lanza `DataIntegrityViolationException` / `IllegalStateException` | Media |
| CP-10 | Favoritos | Protección frente a redirecciones externas (open-redirect) | Inválido | `POST /favoritos/10/toggle` con `redirectTo=https://evil.example.com` | Redirige de forma segura a `/properties/10` | Alta |

---

## 5. Particiones de equivalencia y valores límite

### Particiones de equivalencia

| Dato / condición | Partición válida | Partición inválida | Casos asociados |
|---|---|---|---|
| Rango de fechas en búsqueda | `checkin >= hoy` y `checkout > checkin` | `checkin < hoy` o `checkout <= checkin` | CP-03, `PropertyServiceTest` |
| Puntuación de reseña | `[0.5, 5.0]` en múltiplos de `0.5` | `< 0.5`, `> 5.0`, o decimales no múltiplos de `0.5` | CP-06, `ReviewServiceTest` |
| Contraseña en registro | Longitud `>= 8` caracteres | Nula, vacía o `< 8` caracteres | `UserServiceTest` |

### Valores límite

| Dato / condición | Valores límite relevantes | Comportamiento esperado | Casos asociados |
|---|---|---|---|
| Solapamiento de reservas | `searchCheckIn == booking.checkOut` | No hay solapamiento; inmueble disponible | CP-05, `PropertyRepositoryTest` |
| Longitud de comentario en reseña | `1000` vs `1001` caracteres | `> 1000` lanza `IllegalArgumentException` | `ReviewServiceTest` |
| Puntuación límite | `0.5`, `5.0` vs `0.0`, `5.5` | `0.0` y `5.5` rechazados con excepción | `ReviewServiceTest` |

---

## 6. Pruebas automatizadas implementadas

| ID caso | Clase JUnit | Tipo | Comportamiento protegido | Estado |
|---|---|---|---|---|
| Varios | `RentalPlatformApplicationTests` | Integración | Arranque del contexto Spring | Implementada (1 test) |
| FP-01 | `UserRepositoryTest` | Repositorio (`@DataJpaTest`) | Unicidad de email y consultas de usuario | Implementada (6 tests) |
| FP-01 | `UserServiceTest` | Unitaria | Registro, validación email/contraseña/rol, `findByEmail`, login BCrypt (`#62`) | Implementada (47 tests) |
| FP-01 | `AuthControllerTest` | Web | Rutas `/login`, `/register`, `/dashboard`, `/profile` | Implementada (14 tests) |
| FP-01 | `SecurityConfigTest` | Web / Seguridad | Reglas públicas/protegidas (incluido `/pagos/**`) y CSRF | Implementada (7 tests) |
| FP-04 | `BookingRepositoryTest` | Repositorio (`@DataJpaTest`) | Consulta JPQL de solapamiento de reservas | Implementada (6 tests) |
| FP-04 | `BookingServiceTest` | Unitaria | Invariantes de reserva, fronteras de fechas/aforo, precio y cancelación (`#59`) | Implementada (27 tests) |
| FP-04 | `BookingControllerTest` | Web | Flujo de creación, listado y cancelación | Implementada (6 tests) |
| FP-02, FP-03 | `PropertyRepositoryTest` | Repositorio (`@DataJpaTest`) | Búsqueda multicriterio y exclusión por reservas `#44` | Implementada (7 tests) |
| FP-02, FP-03 | `PropertyServiceTest` | Unitaria | Alta de inmuebles, `parseDate` y validaciones/fronteras de `search` (`#60`) | Implementada (51 tests) |
| FP-02, FP-05 | `PropertyControllerTest` | Web (`@WebMvcTest`) | Control de rol `LANDLORD`, alta, detalle y reseñas | Implementada (9 tests) |
| FP-03 | `HomeControllerTest` | Web | Home pública/autenticada y `/search` | Implementada (4 tests) |
| FP-05 | `ReviewRepositoryTest` | Repositorio (`@DataJpaTest`) | Listado ordenado y conteo por inmueble | Implementada (3 tests) |
| FP-05 | `ReviewServiceTest` | Unitaria | Validación de rangos, tolerancias, comentarios y recálculo de media (`#61`) | Implementada (27 tests) |
| FP-07 | `WishlistRepositoryTest` | Repositorio (`@DataJpaTest`) | Orden, existencia, conteo, borrado y unicidad `(user_id, property_id)` | Implementada (5 tests) |
| FP-07 | `WishlistServiceTest` | Unitaria | Añadir, eliminar, toggle, duplicados y validaciones frontera (`#63`) | Implementada (36 tests) |
| FP-07 | `WishlistControllerTest` | Web (`@WebMvcTest`) | Control de acceso, CSRF, toggle, open-redirect y borrado | Implementada (7 tests) |
| FP-06 | `PaymentRepositoryTest` | Repositorio (`@DataJpaTest`) | Consultas por usuario, orden cronológico y conteo de pagos (`#69`) | Implementada (10 tests) |
| FP-06 | `PaymentServiceTest` | Unitaria | Validación de importes, métodos de pago, tarjeta/Bizum, autorización y preparación del formulario (`#69`, `#67`) | Implementada (47 tests) |
| FP-06 | `PaymentControllerTest` | Web (`@WebMvcTest`) | Control de acceso autenticado, CSRF, formulario `/pagos/nuevo` e historial `/pagos` (`#69`, `#67`) | Implementada (22 tests) |

---

## 7. Revisión de calidad de las pruebas

- [x] Las pruebas están relacionadas con requisitos, criterios o comportamientos relevantes.
- [x] Existen casos válidos, inválidos y límite.
- [x] Las aserciones comprueban resultados significativos (estado, excepciones, modelo, redirecciones).
- [x] No existen pruebas vacías o triviales.
- [x] Todas las pruebas se ejecutan de forma reproducible con Maven (`.\mvnw.cmd clean verify`).

---

## 8. Defecto deliberado — Evidencia S6

- **Objetivo:** Verificar que la suite automatizada detecta una relajación real en la regla de validación temporal de búsqueda (`#19`, caso `CP-03`).
- **Archivo y punto modificado temporalmente:** `src/main/java/es/uclm/rental_platform/service/PropertyService.java` (línea 113).
- **Prueba ejecutada (sin modificar):** `PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError`.
- **Comando:** `.\mvnw.cmd test -Dtest=PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError`
- **Ciclo `verde → rojo → verde`:**
  1. **Verde inicial:** Con `if (!checkout.isAfter(checkin))` → `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`).
  2. **Rojo controlado:** Se sustituyó temporalmente la condición por `if (checkout.isBefore(checkin))` para aceptar `checkin == checkout` → `Tests run: 1, Failures: 1, Errors: 0, Skipped: 0` (`BUILD FAILURE`: `AssertionFailedError: expected: <true> but was: <false>` en `PropertyServiceTest.java:130`).
  3. **Verde restaurado:** Se restauró `if (!checkout.isAfter(checkin))` y se re-ejecutó la prueba (`1/1` verde) y el ciclo completo `.\mvnw.cmd clean verify` (`138/138` verde).
- **Evidencia completa:** Recogida en `docs/ai/AI-02-hito-pruebas-verificacion.md`.

---

## 9. Ejecución reproducible del conjunto de pruebas

### Comandos de referencia

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

### Última ejecución

- **Fecha:** 2026-12-22 (`chore/67-final-sonar-and-docs` @ `d67a640`, integrando PR `#73` de Pagos `#69`, PR `#74` de mantenimiento `#71` y correcciones ADR-002/seguridad `#67`)
- **Resultado:** `BUILD SUCCESS` — **342 tests ejecutados, 0 fallos, 0 errores, 0 omitidos** en **20 clases**.
- **Incidencias:** Ninguna (en JDK 25 se mantiene `mock-maker-subclass` en `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`).

---

## 10. Verificación y relación con cobertura y calidad

### 10.1 Verificación — Cierre S9 · Maven y Surefire

- **Fecha de verificación:** 2026-12-22
- **Rama verificada:** `chore/67-final-sonar-and-docs` (`d67a640`)
- **Comando ejecutado:** `./mvnw clean verify` (en Windows: `.\mvnw.cmd clean verify`)
- **Resultado:** `BUILD SUCCESS` (`Tests run: 342, Failures: 0, Errors: 0, Skipped: 0`)
- **Informes Surefire:** `target/surefire-reports/` (20 clases de test)

### 10.2 Cobertura — JaCoCo (`0.8.14`)

- **Informe generado:** `target/site/jacoco/index.html` y `target/site/jacoco/jacoco.xml` (JaCoCo `0.8.14`)
- **Cobertura global observada (35 clases, incluyendo el módulo `Payment` cubierto por `#69` y `PaymentFormData` de `#67`):**
  - Instrucciones: **89,0 %** (`89,05 %` — `3406` cubiertas / `419` perdidas, sobre `3825`)
  - Ramas: **79,8 %** (`79,81 %` — `344` cubiertas / `87` perdidas, sobre `431`)
  - Líneas: **88,5 %** (`88,49 %` — `792` cubiertas / `103` perdidas, sobre `895`)
  - Métodos: **85,1 %** (`85,10 %` — `217` cubiertos / `38` perdidos, sobre `255`)
  - Clases: **35 / 35** ejercitadas
- **Cobertura por paquete (instrucciones / ramas / líneas):**
  - `es.uclm.rental_platform.service`: **95,5 %** / **96,9 %** / **96,3 %**
  - `es.uclm.rental_platform.web`: **87,4 %** / **59,6 %** / **88,2 %**
  - `es.uclm.rental_platform.domain`: **77,9 %** / **45,6 %** / **77,2 %**
  - `es.uclm.rental_platform.persistence`: **87,5 %** / — / **88,5 %**
  - `es.uclm.rental_platform.security`: **100,0 %** / — / **100,0 %**
  - `es.uclm.rental_platform.service.exception`: **100,0 %** / — / **100,0 %**
  - `es.uclm.rental_platform` (`RentalPlatformApplication`): **37,5 %** / — / **33,3 %**

### 10.3 Interpretación y decisión

- **Evolución tras `#69` (PR `#73`) y `#67`:** Tomando como referencia común con `docs/quality/QUALITY_PLAN.md` la pasada intermedia S9 (`262` tests en `17` clases, `70,3 %` instrucciones `2662/3785`, `57,4 %` ramas `252/439`), la incorporación de la suite dedicada de `Payment` (`#69`, PR `#73`) y las pruebas de los refactors ADR-002 y seguridad de `/pagos/**` (`#67`) elevan el total a **342 tests en 20 clases** y recuperan la cobertura global hasta **89,0 % de instrucciones (`+744` cubiertas, `+18,7 pp`)**, **79,8 % de ramas (`+92` cubiertas, `+22,4 pp`)** y **88,5 % de líneas**, alcanzando `35/35` clases ejercitadas y `100,0 %` en `security` y `service.exception`.
- **Mantenibilidad de la suite (`#67`):** Se parametrizaron con `@ParameterizedTest` los grupos repetitivos señalados por SonarQube (`java:S5976`) en `UserServiceTest` y `PropertyServiceTest` (`57c9406`), y se alinearon `WishlistControllerTest`, `PaymentServiceTest`, `PaymentControllerTest` y `SecurityConfigTest` con la separación de capas ADR-002 y la protección autenticada de `/pagos/**` (`342/342` en verde).
- **Decisión:** Mantener sin pruebas artificiales los getters defensivos de compatibilidad de `Property` y el punto de entrada `RentalPlatformApplication.main`.

### 10.4 Sonar — S9 · Reanálisis final y necesidades de prueba

- **Análisis final de referencia:** `2026-12-22T12:49:04+0000`, rama `chore/67-final-sonar-and-docs` (`d67a640`, Analysis ID `c7007f3f-45db-4e40-a6fe-8aaf9ab02bce`, Task ID `c5654462-882f-416d-aece-701c25b3c6e2`; detalle completo en `docs/quality/QUALITY_PLAN.md`).
- **Quality Gate:** **Passed (`OK`)** (`over-compliant`, `6/6` condiciones en verde).
- **Métricas principales en SonarQube:**
  - **Código nuevo:** `0` incidencias (`new_violations: 0`), cobertura en código nuevo **`96,6 %`** (umbral `>= 75 %`), duplicación en código nuevo **`0,0 %`** (umbral `<= 3 %`), mantenibilidad **`A`**.
  - **Bugs (Reliability):** `0`
  - **Vulnerabilidades (Security):** `0`
  - **Code Smells (Maintainability):** `85` totales (`BLOCKER: 1`, `CRITICAL: 14`, `MAJOR: 48`, `MINOR: 22`, `INFO: 0`; deuda técnica estimada: `851 min` / `14 h 11 min`).
- **Relación con pruebas y mantenimiento:** Las suites ampliadas de `PropertyServiceTest` (`51` tests), `ReviewServiceTest` (`27` tests), `UserServiceTest` (`47` tests), `Payment*Test` (`79` tests) y `SecurityConfigTest` (`7` tests) garantizan ausencia de regresiones en `#71` y `#67`, además de aportar red de seguridad para futuros refactors en `ReviewService`, `UserService`, `HomeController` y `PaymentService`.

---

## 11. Pendientes y evolución del plan

| Pendiente / mejora | Motivo | Prioridad | Responsable | Estado |
|---|---|---|---|---|
| Evidencia defecto deliberado S6 y ficha `AI-02` | Completar el cierre formal del Hito 2 | Alta | Equipo AlohaRent | Completado |
| Ampliación de tests de diseño en servicios (`#59`–`#63`) | Cubrir fronteras y particiones en `Booking`, `Property`, `Review`, `User` y `Wishlist` | Alta | Equipo AlohaRent | Completado |
| Integración con SonarQube (S8) y reanálisis final (S9) | Obtener línea base y validar Quality Gate `OK` tras mantenimiento | Media | Equipo AlohaRent | Completado |
| Pruebas de `Payment` (`Repository`/`Service`/`Controller`, `#69`) | Cubrir el módulo `#20` (`FP-06`) en `develop` mediante PR `#73` | Alta | Equipo AlohaRent | Completado |

---

## 12. Resumen del estado de pruebas

El proyecto cuenta con **342 tests automatizados** en **20 clases** reproducibles con `./mvnw clean verify` (`.\mvnw.cmd clean verify`) cubriendo usuarios/seguridad, reservas, inmuebles, búsqueda por disponibilidad, reseñas, favoritos (`Wishlist`) y pagos (`Payment`), con **89,0 % de cobertura global de instrucciones** (`79,8 %` ramas, `88,5 %` líneas, `85,1 %` métodos) sobre las **35 / 35 clases** medidas por JaCoCo `0.8.14`. El reanálisis final en SonarQube (`2026-12-22`, Analysis ID `c7007f3f-45db-4e40-a6fe-8aaf9ab02bce`) supera el **Quality Gate (`OK`)** con `0` incidencias en código nuevo, `96,6 %` de cobertura en código nuevo, `0,0 %` de duplicación en código nuevo, `0` bugs y `0` vulnerabilidades.
