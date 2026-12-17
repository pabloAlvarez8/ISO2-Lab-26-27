# Plan de Calidad — AlohaRent (`es.uclm.rental_platform`)

> **Ingeniería del Software II · Laboratorio 2026-2027**
> Documento vivo de calidad del proyecto. Recoge los objetivos de calidad, la deuda técnica conocida, la línea base de SonarQube (S8) y la priorización justificada de incidencias para mantenimiento y evolución.

## 1. Identificación

- **Equipo / empresa:** AlohaRent
- **Integrantes:** Pablo Álvarez Peinado, Daira Lucia Garcia Mendez, Adrián Rafael de la Cruz de la Rosa, Alberto López Alcázar, Daniel Fernandez Palacios
- **Repositorio:** `pabloAlvarez8/ISO2-Lab-26-27`
- **Versión del documento:** 0.1
- **Fecha de creación:** 2026-12-17
- **Sprint / bloque actual:** Bloque 2–3 (S8 Calidad y preparación de S9 Mantenimiento)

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

### 3.2. Deuda técnica y limitaciones vigentes
| ID | Descripción | Impacto | Estado / Decisión |
|---|---|---|---|
| DT-01 | Base de datos H2 en memoria (`jdbc:h2:mem:rentaldb`) con `ddl-auto=update` | Los datos creados en ejecución no persisten tras reiniciar | Aceptada temporalmente para el entorno de laboratorio |
| DT-02 | `GET /logout` permitido en `SecurityConfig` | Práctica no recomendada frente a `POST /logout` con CSRF | Mantenida temporalmente para compatibilidad con `SecurityConfigTest` |
| DT-03 | Integración del módulo de Pagos (`#20`, PR #43 en `develop`) pendiente en `main` | Funcionalidad de pasarela de pago aún no unificada en `main` | Pendiente de integración controlada |
| DT-04 | Complejidad y bloques repetidos en métodos de búsqueda, reseñas y controladores | Dificulta lectura, pruebas y evolución futura | A priorizar con la línea base de SonarQube (S8–S9) |

---

## 4. Criterios de revisión y Definition of Done (DoD)

- Compilación y verificación limpia en green: `.\mvnw.cmd clean verify` (`138/138` pruebas Surefire pasando en `17` clases, `0` fallos, `0` errores).
- Informe de cobertura JaCoCo (`0.8.14`) generado en `target/site/jacoco/jacoco.xml` y revisable en `target/site/jacoco/index.html` (`82,8 %` instrucciones, `63,6 %` ramas, `83,3 %` líneas sobre `27` clases).
- Todo cambio entra mediante rama específica, commits atómicos y Pull Request revisada por pares, sin secretos ni credenciales en el historial.
