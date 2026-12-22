# Retrospectiva del Equipo — AlohaRent (`es.uclm.rental_platform`)

> **Ingeniería del Software II · Laboratorio 2026-2027 (Sesión S10 · Cierre y defensa)**
> Análisis retrospectivo del proyecto **AlohaRent** (`pabloAlvarez8/ISO2-Lab-26-27`) tras completar los tres bloques de desarrollo funcional, pruebas/verificación y aseguramiento de calidad (`345/345` tests en `20` clases, `89,8 %` cobertura de instrucciones en JaCoCo, `0 BLOCKER / 0 CRITICAL`, `0` Security Hotspots y Quality Gate `OK` en SonarQube).

---

## 1. Identificación

- **Equipo / empresa:** AlohaRent (Grupo 08)
- **Integrantes:** Pablo Álvarez Peinado, Daira Lucía García Méndez, Adrián Rafael de la Cruz de la Rosa, Alberto López Alcázar y Daniel Fernández Palacios (Portavoz)
- **Fecha de cierre:** 2026-12-22
- **Alcance revisado:** Sesiones S0–S10 (Hitos 1, 2 y 3, integración final en `develop` y preparación de entrega en `main`)

---

## 2. Mantener / Mejorar / Evitar

### Mantener (prácticas que funcionaron bien y repetiríamos)

- **Arquitectura en capas estricta (`ADR-002`) con inyección por constructor:** Mantener la separación `Controller -> Service -> Repository -> Persistence`, `@Transactional` exclusivamente en `@Service` y `FetchType.LAZY` con `@EntityGraph`/`LEFT JOIN FETCH` permitió detectar y corregir limpiamente fugas de capa (`#46`, `#67` en `WishlistController` y `PaymentController`, y PR `#76` en `BookingController`) sin efectos colaterales.
- **Estrategia de pruebas por capas y verificación reproducible:** Combinar tests unitarios con Mockito, slices `@DataJpaTest` y `@WebMvcTest`, y exigir `.\mvnw.cmd clean verify` en verde como criterio de integración (DoD) nos dio una red de seguridad real (`345/345` tests, `89,82 %` de instrucciones y `80,37 %` de ramas en JaCoCo) para refactorizar `PropertyService`, `UserService`, `ReviewService`, `PaymentService` y `HomeController` sin regresiones.
- **Validación de eficacia con defecto deliberado (S6):** El ciclo `verde → rojo → verde` sobre `PropertyService.search` (`!checkout.isAfter(checkin)` → `checkout.isBefore(checkin)`) confirmó que `PropertyServiceTest#search_WhenCheckOutNotAfterCheckIn_ReturnsError` protege reglas de negocio reales y no métricas vacías.
- **Reglas explícitas y skills reutilizables en `AGENTS.md`:** Formalizar el contrato técnico y las skills de revisión de tests (S6), verificación (S7) y análisis de calidad (S8) evitó respuestas genéricas, aceleró las revisiones técnicas y mantuvo la trazabilidad en `AI_USAGE.md` y `docs/ai/AI-01..03`.
- **Honestidad metodológica con métricas de SonarQube:** Separar el impacto de cambios externos del servidor (`Software&Solutions` `639 → 604` reglas el `2026-12-22`) de nuestras propias mejoras en `#71`, `#67` y `#78` dio rigor real al `QUALITY_PLAN.md` y a la defensa.

### Mejorar (aspectos que debemos perfeccionar en próximos proyectos)

- **Integración temprana de módulos y sus pruebas:** El módulo de Pagos (`#20`, PR `#43`) convivió en `develop` sin su suite de pruebas hasta `#69` (PR `#73`), provocando una caída temporal de cobertura (`82,8 % → 70,3 %`) y posponiendo la detección de deuda arquitectónica en `PaymentController` y `SecurityConfig`. En futuros sprints, cada funcionalidad debe entrar con sus pruebas unitarias, de repositorio y web en la misma iteración.
- **Pruebas extremo a extremo (E2E) tempranas en navegador:** Al ejecutar la prueba E2E completa al final de S9 detectamos un fallo real de experiencia de usuario (`/my-bookings` seguía mostrando el botón `Pagar` tras completar un pago) que requirió la PR `#76` de último ajuste. Incorporar un *smoke test* E2E al cerrar cada bloque evitaría correcciones tardías.
- **Sincronización continua entre código y documentación viva:** Mantener actualizados en paralelo `README.md`, `TEST_PLAN.md`, `QUALITY_PLAN.md` y `AI_USAGE.md` al cerrar cada PR evita pequeñas discrepancias de cifras entre iteraciones (como el salto `342 → 345` tests tras PR `#76`).
- **Estandarización temprana del entorno de ejecución:** Resolver desde S0 las particularidades de entorno (JDK local, ruta Windows con caracteres acentuados en Mockito con `mock-maker-subclass` y versión de JaCoCo `0.8.14`) ahorra tiempo de depuración durante las sesiones de pruebas.

### Evitar (errores o antipatrones que no debemos repetir)

- **Reaccionar de forma mecánica al ruido del perfil de SonarQube:** En S8 aparecieron `1152` code smells, de los cuales `950` (`82,5 %`) eran reglas de estilo/cabecera (`S1106`, `S1120`, `S2698`, `S3578`, `S1451`). Aplicar un formateo masivo sin criterio habría contaminado el historial Git sin aportar valor funcional; priorizar por impacto real (`BLOCKER`, `CRITICAL`, complejidad y seguridad) evitó ese error.
- **Dejar rutas sensibles en `permitAll()` por comodidad inicial:** Permitir acceso anónimo a `/pagos/**` y `/payments/**` en `SecurityConfig` fue un riesgo de seguridad evitable que solo se cerró en `#67` (PR `#75`). Toda ruta nueva debe nacer protegida por defecto.
- **Acercar repositorios directamente a controladores web para ahorrar un método en servicio:** Los accesos directos desde `PropertyController`, `BookingController`, `WishlistController` y `PaymentController` rompían ADR-002 y dificultaban el testeo con `@WebMvcTest`.
- **Perseguir el `100 %` de cobertura con tests triviales:** Evitar tests artificiales sobre getters/setters o `RentalPlatformApplication.main` mantiene la suite rápida, legible y centrada en invariantes de negocio.

---

## 3. Análisis por las 4 dimensiones de retrospectiva

### 3.1. Producto

- **Qué quedó sólido:**
  - Los 7 flujos funcionales clave funcionan de extremo a extremo con persistencia JPA/H2 y protección CSRF/BCrypt: autenticación y roles (`TENANT`/`LANDLORD`), publicación de inmuebles, búsqueda multicriterio con exclusión real por reservas `CONFIRMED` solapadas (`NOT EXISTS`), reservas y cancelaciones autorizadas, reseñas con medias estrellas (`0.5`–`5.0`) y recálculo atómico, lista de deseos (`/favoritos`) y pasarela de pagos simulada (`/pagos/nuevo`, `/pagos`) integrada con el estado `✓ Pagada` en `/my-bookings`.
  - Red de seguridad automatizada robusta: **`345/345` tests** en `20` clases, **`89,82 %` de cobertura de instrucciones** (`80,37 %` ramas, `89,16 %` líneas, `35/35` clases) y SonarQube en **Quality Gate `OK`** con **`0` bugs, `0` vulnerabilidades, `0 BLOCKER`, `0 CRITICAL` y `0` Security Hotspots** (`50` code smells `MAJOR`/`MINOR`, `608 min`).
- **Qué quedó débil:**
  - Base de datos H2 en memoria (`jdbc:h2:mem:rentaldb`), lo que impide persistencia entre reinicios fuera del entorno de laboratorio.
  - Pasarela de pagos simulada sin integración con proveedor externo real ni flujo de reembolsos al cancelar una reserva ya pagada.
  - Falta de pruebas automatizadas E2E en navegador dentro del pipeline Maven (la validación E2E se realizó de forma manual guiada).
- **Qué deuda técnica aceptamos de forma consciente:**
  - `DT-01` (H2 en memoria): aceptada para reproducibilidad inmediata en laboratorio; el modelo JPA es portable a PostgreSQL/MySQL.
  - `DT-02` (`GET /logout` permitido en `SecurityConfig`): mantenida por compatibilidad con la navegación actual y `SecurityConfigTest`.
  - `50` code smells restantes de severidad `MAJOR` (`32`) y `MINOR` (`18`) sin impacto funcional (números mágicos menores `S109`, exceso de parámetros en búsqueda `S107` a encapsular en un DTO futuro, getters de compatibilidad en `Property` `S4144`/`S2047`/`S1448` y paquete legado `persistence/`), además de `@Table(name = "users")` / `"bookings"` sin escape explícito.

### 3.2. Proceso

- **Dónde perdimos tiempo:**
  - Depuración de incompatibilidades locales en S6–S7 (JDK 25 con ruta Windows acentuada en Mockito y actualización de JaCoCo a `0.8.14`) y en S8–S9 (acceso al servidor SonarQube mediante VPN UCLM y `403` en `api/measures/component` para el token de análisis).
  - Re-trabajo derivado de tener el módulo de Pagos (`#20`) en `develop` separado de sus tests (`#69`), lo que obligó a encadenar varias pasadas de verificación y reanálisis hasta recuperar el Quality Gate `OK`.
- **Qué decisión fue crítica:**
  - Exigir **`.\mvnw.cmd clean verify` en verde + Pull Request revisada por pares** y aplicar la priorización de SonarQube basada en impacto real (resolver primero complejidad y seguridad en `#71` y `#67`, y rematar las 15 incidencias `BLOCKER`/`CRITICAL` en `#78`) en lugar de tocar formato masivo.
  - Ejecutar una prueba E2E completa en navegador antes del cierre, que permitió detectar y corregir el estado `✓ Pagada` en `/my-bookings` (PR `#76`).
- **Qué mejoraríamos:**
  - Integrar pruebas y documentación en la misma PR que cada historia de usuario (Definition of Done más estricta por funcionalidad).
  - Automatizar un chequeo mínimo de CI (compilación + `mvnw verify`) en cada PR para detectar regresiones o desviaciones de cobertura al instante.

### 3.3. Uso de IA

- **Dónde aportó valor real:**
  - Aceleró el análisis sistemático de la línea base de SonarQube (separando el `82,5 %` de ruido de estilo de las incidencias estructurales reales), la propuesta de particiones de equivalencia y valores límite en servicios (`#59`–`#63`, `#69`), la identificación de refactors acotados de complejidad ciclomática/cognitiva (`#71`, `#78`) y la estructuración de la documentación técnica y de calidad (`QUALITY_PLAN.md`, `TEST_PLAN.md`, `AI-01..03`).
- **Dónde falló o mostró limitaciones:**
  - En ocasiones propuso soluciones demasiado amplias si no se acotaba el alcance exacto (por ejemplo, riesgo de añadir tests triviales o tocar clases fuera de la tarea) o asumió métricas de iteraciones anteriores sin re-verificar el informe real de Maven/SonarQube.
  - Al mover código existente a métodos privados durante un refactor (`PropertyService.search`), apareció una incidencia nueva (`java:S109` por `5.0`) que solo se detectó al ejecutar el reanálisis real en SonarQube.
- **Qué no aceptamos:**
  - No aceptamos cambios sin plan revisado previamente por el equipo ni modificaciones que debilitaran aserciones o eliminaran tests para forzar un verde.
  - No aceptamos formateos masivos para maquillar el contador de SonarQube ni cifras estimadas sin evidencia directa de `.\mvnw.cmd clean verify`, JaCoCo o SonarQube.
  - Todas las decisiones de arquitectura, priorización de deuda técnica y gestión del control de versiones e integración en GitHub se mantuvieron bajo control humano del equipo.

### 3.4. Equipo

- **Cómo nos organizamos:**
  - Flujo Gitflow (`main` protegida, `develop` de integración y ramas por issue `feat/`, `fix/`, `refactor/`, `test/`, `docs/`, `chore/`), seguimiento por issues en GitHub y revisión cruzada por pares antes de integrar cada PR.
  - Reparto modular por vertical slices y por hitos, coordinado por el portavoz y con criterios comunes recogidos en `README.md`, `AGENTS.md` y los planes vivos de pruebas y calidad.
- **Qué asumió cada uno:**
  - **Pablo Álvarez Peinado:** Administración del repositorio y protección de `main`, arquitectura base, integración y revisión de PRs finales.
  - **Daniel Fernández Palacios (Portavoz):** Coordinación de hitos, comunicación y guion de defensa, seguimiento de calidad/SonarQube y consolidación de evidencias (`AI_USAGE.md`, `QUALITY_PLAN.md`).
  - **Adrián Rafael de la Cruz de la Rosa:** Plan de pruebas (`TEST_PLAN.md`), estrategia de verificación (S6–S7), casos límite y validación de cobertura JaCoCo.
  - **Daira Lucía García Méndez y Alberto López Alcázar:** Desarrollo de módulos funcionales verticales (inmuebles, búsqueda, reservas, reseñas, favoritos y pagos), vistas Thymeleaf, corrección de defectos y revisión por pares.
- **Qué aprendimos:**
  - Una buena arquitectura en capas y una suite de pruebas enfocada en reglas de negocio convierten el mantenimiento en una actividad controlada y predecible.
  - Las métricas (cobertura, code smells, Quality Gate) solo son útiles si se interpretan con criterio de ingeniería y contexto, no como objetivos ciegos.
  - La IA multiplica la productividad cuando el equipo impone reglas claras, verifica siempre contra compilación/pruebas/SonarQube reales y conserva la responsabilidad técnica completa.
