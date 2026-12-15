# TEST_PLAN — Plan de Pruebas del Proyecto

> **Ingeniería del Software II · Laboratorio 2026-2027**  
> Este documento recoge la estrategia global de pruebas del proyecto **AlohaRent** (`es.uclm.rental_platform`) y se actualiza progresivamente durante las sesiones S6–S8 y el resto del desarrollo.

---

## 1. Identificación

- **Equipo / empresa:** AlohaRent
- **Repositorio:** `pabloAlvarez8/ISO2-Lab-26-27`
- **Versión del documento:** 0.3
- **Responsable de mantener el plan:** Adrián Rafael de la Cruz de la Rosa (y equipo AlohaRent)
- **Sprint / iteración actual:** Bloque 2 — Pruebas y verificación automatizada (S6–S7 · Hito 2 cerrado)
- **Última actualización:** 2026-12-15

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
| Unitaria | Para comprobar reglas de negocio y validaciones en servicios de forma aislada con Mockito | `PropertyServiceTest`, `ReviewServiceTest`, `BookingServiceTest`, `UserServiceTest` |
| Integración / Repositorio | Para comprobar consultas JPQL, restricciones únicas y persistencia JPA en H2 | `PropertyRepositoryTest`, `ReviewRepositoryTest`, `BookingRepositoryTest`, `UserRepositoryTest` |
| Web / Controlador | Para comprobar rutas HTTP, control de acceso/CSRF, redirecciones y vistas Thymeleaf | `PropertyControllerTest`, `HomeControllerTest`, `AuthControllerTest`, `BookingControllerTest`, `SecurityConfigTest` |

---

## 3. Funcionalidades y comportamientos prioritarios

| ID | Funcionalidad / comportamiento | Issue o requisito relacionado | Motivo de prioridad | Estado de pruebas |
|---|---|---|---|---|
| FP-01 | Registro, login, roles y seguridad CSRF | `#17` | Controla acceso y protección de rutas y contraseñas BCrypt | Cubierto |
| FP-02 | Alta y validación de inmuebles | `#23` | Evita duplicados por dirección, precios negativos o capacidad inválida | Cubierto |
| FP-03 | Búsqueda multicriterio y exclusión por reservas confirmadas | `#19`, `#44` | Regla crítica de negocio para no mostrar inmuebles ocupados en fechas solapadas | Cubierto |
| FP-04 | Creación y cancelación de reservas sin solapamiento | `#31`, `#45` | Protege integridad de fechas, capacidad y permisos de inquilino | Cubierto |
| FP-05 | Publicación de reseñas y recálculo de media en `Property` | `#22` | Garantiza intervalos válidos (`0.5`–`5.0`) y coherencia en filtros por puntuación | Cubierto |
| FP-06 | Pasarela de pagos e historial de transacciones | `#20` (en `develop`) | Pendiente de integración desde `develop` a `main` para incorporar sus pruebas | Pendiente |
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
| FP-01 | `UserServiceTest` | Unitaria | Registro, validación email/contraseña, login BCrypt | Implementada (15 tests) |
| FP-01 | `AuthControllerTest` | Web | Rutas `/login`, `/register`, `/dashboard`, `/profile` | Implementada (14 tests) |
| FP-01 | `SecurityConfigTest` | Web / Seguridad | Reglas públicas/protegidas y CSRF | Implementada (6 tests) |
| FP-04 | `BookingRepositoryTest` | Repositorio (`@DataJpaTest`) | Consulta JPQL de solapamiento de reservas | Implementada (6 tests) |
| FP-04 | `BookingServiceTest` | Unitaria | Invariantes de reserva, precio y cancelación | Implementada (11 tests) |
| FP-04 | `BookingControllerTest` | Web | Flujo de creación, listado y cancelación | Implementada (6 tests) |
| FP-02, FP-03 | `PropertyRepositoryTest` | Repositorio (`@DataJpaTest`) | Búsqueda multicriterio y exclusión por reservas `#44` | Implementada (7 tests) |
| FP-02, FP-03 | `PropertyServiceTest` | Unitaria | Alta de inmuebles, `parseDate` y validaciones de búsqueda | Implementada (16 tests) |
| FP-02, FP-05 | `PropertyControllerTest` | Web (`@WebMvcTest`) | Control de rol `LANDLORD`, alta, detalle y reseñas | Implementada (9 tests) |
| FP-03 | `HomeControllerTest` | Web | Home pública/autenticada y `/search` | Implementada (4 tests) |
| FP-05 | `ReviewRepositoryTest` | Repositorio (`@DataJpaTest`) | Listado ordenado y conteo por inmueble | Implementada (3 tests) |
| FP-05 | `ReviewServiceTest` | Unitaria | Validación de rangos, comentarios y recálculo de media | Implementada (11 tests) |
| FP-07 | `WishlistRepositoryTest` | Repositorio (`@DataJpaTest`) | Orden, existencia, conteo, borrado y unicidad `(user_id, property_id)` | Implementada (5 tests) |
| FP-07 | `WishlistServiceTest` | Unitaria | Añadir, eliminar, toggle, duplicados y validaciones | Implementada (11 tests) |
| FP-07 | `WishlistControllerTest` | Web (`@WebMvcTest`) | Control de acceso, CSRF, toggle, open-redirect y borrado | Implementada (7 tests) |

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

- **Fecha:** 2026-12-15 (`main` @ `b02dee1`)
- **Resultado:** `BUILD SUCCESS` — **138 tests ejecutados, 0 fallos, 0 errores, 0 omitidos**.
- **Incidencias:** Ninguna (en JDK 25 con ruta de usuario acentuada se configuró `mock-maker-subclass` en `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`).

---

## 10. Verificación y relación con cobertura y calidad

### 10.1 Verificación — S7 · Maven y Surefire

- **Fecha de verificación:** 2026-12-15
- **Rama verificada:** `main` (`b02dee1`)
- **Comando ejecutado:** `.\mvnw.cmd clean verify`
- **Resultado:** `BUILD SUCCESS` (`Tests run: 138, Failures: 0, Errors: 0, Skipped: 0`)
- **Informes Surefire:** `target/surefire-reports/` (17 clases de test)

### 10.2 Cobertura — S7 · JaCoCo

- **Informe generado:** `target/site/jacoco/index.html` y `target/site/jacoco/jacoco.xml` (JaCoCo `0.8.14`)
- **Cobertura global observada:**
  - Instrucciones: **82,8 %** (`2427` cubiertas / `504` perdidas)
  - Ramas: **63,6 %** (`215` cubiertas / `123` perdidas)
  - Líneas: **83,3 %** (`573` cubiertas / `115` perdidas)
  - Clases: **27 / 27** ejercitadas
- **Cobertura por paquete (instrucciones / ramas):**
  - `es.uclm.rental_platform.service`: **88,5 %** / **79,7 %**
  - `es.uclm.rental_platform.web`: **84,4 %** / **53,3 %**
  - `es.uclm.rental_platform.domain`: **67,6 %** / **33,3 %**
  - `es.uclm.rental_platform.persistence`: **87,5 %**
  - `es.uclm.rental_platform.security`: **100,0 %**
  - `es.uclm.rental_platform.service.exception`: **100,0 %**
  - `es.uclm.rental_platform` (`RentalPlatformApplication`): **37,5 %**

### 10.3 Interpretación y decisión — S7

- **Carencia o riesgo detectado:** Quedan ramas secundarias en constructores/getters de compatibilidad de `Property` (`domain`, 33,3 % ramas), las nuevas ramas de validación estricta de rol y `findByEmail` añadidas recientemente en `UserService` (`10` ramas perdidas), y la pasarela de pagos (`feat/20-pago`, actualmente solo en `develop`).
- **Decisión:** Mantener sin cambios artificiales en `main` las ramas de compatibilidad de `Property` tras cubrir servicios, repositorios y controladores de inmuebles, búsqueda, reseñas y favoritos; incorporar pruebas equivalentes para `Payment` cuando `develop` se integre en `main`, y dejar anotada la ampliación menor de `UserServiceTest` para las ramas nuevas de rol/`findByEmail`.

### 10.4 Sonar — S8 · Contexto para nuevas necesidades de prueba

> Pendiente de ejecutar análisis en SonarQube (S8) y vincular con `docs/quality/QUALITY_PLAN.md`.

---

## 11. Pendientes y evolución del plan

| Pendiente / mejora | Motivo | Prioridad | Responsable | Estado |
|---|---|---|---|---|
| Evidencia defecto deliberado S6 y ficha `AI-02` | Completar el cierre formal del Hito 2 | Alta | Equipo AlohaRent | Completado |
| Pruebas de `Payment` (`Repository`/`Service`/`Controller`) | La funcionalidad está en `develop` pendiente de merge a `main` | Alta | Equipo AlohaRent | Pendiente |
| Integración con SonarQube (S8) | Obtener línea base de calidad y cobertura en servidor | Media | Equipo AlohaRent | Pendiente |
| Cubrir ramas nuevas de validación de rol y `findByEmail` en `UserService` | Últimos commits en `main` añadieron validaciones de rol y búsqueda por email | Baja | Equipo AlohaRent | Pendiente |

---

## 12. Resumen del estado de pruebas

El proyecto cuenta con **138 tests automatizados** en **17 clases** reproducibles con `.\mvnw.cmd clean verify` cubriendo usuarios/seguridad, reservas, inmuebles, búsqueda por disponibilidad, reseñas y favoritos (`Wishlist`), con **82,8 % de cobertura global de instrucciones** medida por JaCoCo `0.8.14`. Con el experimento de defecto deliberado (`verde → rojo → verde`) y la ficha `docs/ai/AI-02-hito-pruebas-verificacion.md` queda cerrado formalmente el **Hito 2**; permanecen pendientes las pruebas de `Payment` (sujetas a su integración desde `develop`), las ramas nuevas de `UserService` y la conexión con SonarQube en S8.
