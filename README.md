# AlohaRent — ISO2-Lab-26-27

Plataforma web para la gestión de alquiler de viviendas desarrollada para el laboratorio de Ingeniería del Software II (curso 2026-2027).

## Equipo

- **Empresa:** AlohaRent
- **Integrantes:**
  - Pablo Álvarez Peinado
  - Daira Lucía García Méndez
  - Adrián Rafael de la Cruz de la Rosa
  - Alberto López Alcázar
  - Daniel Fernández Palacios
- **Portavoz:** Daniel Fernández Palacios

## Objetivo

Desarrollar una plataforma web para la gestión de alquiler de viviendas siguiendo un proceso iterativo e incremental de ingeniería del software, con arquitectura por capas, pruebas automatizadas y control continuo de calidad.

## Estado

Cierre de documentación, retrospectiva S10, pruebas automatizadas y aseguramiento de calidad. Con fichas de evidencia completadas para el **Hito 1 (Desarrollo funcional)**, el **Hito 2 (Pruebas y verificación automatizada)** y el **Hito 3 (Mantenimiento de la calidad)** (`AI-01`, `AI-02` y `AI-03`), **345/345 tests automatizados** en **20 clases** (`BUILD SUCCESS`), **89,8 % de cobertura de instrucciones** (`80,4 %` ramas, `89,2 %` líneas, `86,4 %` métodos sobre `35/35` clases en JaCoCo) y **Quality Gate `OK`** en SonarQube (**`0 BLOCKER / 0 CRITICAL`**, `0` bugs, `0` vulnerabilidades, `0` Security Hotspots, `50` code smells `MAJOR`/`MINOR`, `0` incidencias en código nuevo y `93,5 %` cobertura en código nuevo).

## Funcionalidades principales

- **Autenticación y seguridad:** Registro e inicio de sesión con cifrado BCrypt, control de roles (`TENANT` y `LANDLORD`), perfil de usuario y protección CSRF.
- **Gestión de inmuebles:** Publicación de alojamientos restringida a propietarios (`LANDLORD`) y vista de detalle con información y reseñas.
- **Búsqueda multicriterio:** Filtrado por destino, tipo, precio, capacidad, valoración, reseñas y rango de fechas con exclusión de alojamientos con reservas confirmadas solapadas.
- **Reservas:** Solicitud, cálculo automático de importe por noches, prevención de solapamiento de fechas, consulta de historial (`/my-bookings`) y cancelación autorizada.
- **Valoraciones y reseñas:** Publicación de reseñas (`0.5`–`5.0` estrellas) con recálculo atómico de la puntuación media y contador por alojamiento.
- **Lista de deseos (Favoritos):** Guardado, consulta (`/favoritos`) y eliminación de alojamientos favoritos por usuario.
- **Pagos:** Pasarela de pago simulada persistente (`/pagos/nuevo`) e historial de transacciones (`/pagos`) protegidos con autenticación y vinculados a reservas y alojamientos.

## Stack tecnológico

- **Lenguaje y Framework:** Java 21, Spring Boot `3.3.4`, Spring MVC
- **Vistas:** Thymeleaf (HTML renderizado en servidor)
- **Persistencia:** Spring Data JPA y H2 (base de datos en memoria)
- **Seguridad:** Spring Security
- **Pruebas:** JUnit 5, Spring Boot Test / MockMvc, Mockito y Maven Surefire
- **Cobertura y Calidad:** JaCoCo `0.8.14` y SonarQube (`sonar-maven-plugin` `4.0.0.4121`)

## Construcción y Ejecución

### Requisitos

- Java 21 (o JDK compatible configurado)
- Maven Wrapper incluido en el repositorio (`mvnw` / `mvnw.cmd`)

### Comandos en macOS / Linux (`./mvnw`)

```bash
# Ejecutar pruebas automatizadas
./mvnw test

# Limpiar, compilar, ejecutar pruebas y generar informes (Surefire + JaCoCo)
./mvnw clean verify

# Iniciar la aplicación en local
./mvnw spring-boot:run

# Ejecutar análisis estático en SonarQube (requiere variable de entorno SONAR_TOKEN)
./mvnw clean verify sonar:sonar
```

### Comandos en Windows (`.\mvnw.cmd`)

```powershell
# Ejecutar pruebas automatizadas
.\mvnw.cmd test

# Limpiar, compilar, ejecutar pruebas y generar informes (Surefire + JaCoCo)
.\mvnw.cmd clean verify

# Iniciar la aplicación en local
.\mvnw.cmd spring-boot:run

# Ejecutar análisis estático en SonarQube (requiere variable de entorno SONAR_TOKEN)
.\mvnw.cmd clean verify sonar:sonar
```

### URLs útiles

- **Aplicación web:** [http://localhost:8080/](http://localhost:8080/)
- **Consola H2:** [http://localhost:8080/h2-console](http://localhost:8080/h2-console) (JDBC URL: `jdbc:h2:mem:rentaldb`, usuario: `sa`, contraseña vacía)
- **Detener la aplicación:** `Ctrl + C` en la terminal de ejecución.

### Informes generados

Tras ejecutar `./mvnw clean verify` (o `.\mvnw.cmd clean verify`):

- **Resultados de pruebas (Surefire):** `target/surefire-reports/`
- **Cobertura de código (JaCoCo HTML):** `target/site/jacoco/index.html`
- **Cobertura para SonarQube (JaCoCo XML):** `target/site/jacoco/jacoco.xml`

## Documentación del Proyecto

- [`docs/technical/`](docs/technical/README.md): Base técnica, comandos de ejecución y justificación de dependencias.
- [`docs/decisions/`](docs/decisions/README.md): Registro de decisiones de arquitectura (ADRs) y diseño.
- [`docs/diagrams/`](docs/diagrams/README.md): Modelos de casos de uso y diagrama del modelo de dominio.
- [`docs/risks/`](docs/risks/README.md): Riesgos identificados y mitigaciones.
- [`docs/testing/TEST_PLAN.md`](docs/testing/TEST_PLAN.md): Plan de pruebas, casos límite, defecto deliberado y cobertura JaCoCo.
- [`docs/quality/QUALITY_PLAN.md`](docs/quality/QUALITY_PLAN.md): Plan de calidad, deuda técnica y evolución en SonarQube (`0 BLOCKER / 0 CRITICAL`).
- [`docs/retrospective/README.md`](docs/retrospective/README.md): Retrospectiva del equipo (S10): Mantener/Mejorar/Evitar y análisis en 4 dimensiones (Producto, Proceso, IA y Equipo).
- [`docs/ai/AI-01-hito-funcional.md`](docs/ai/AI-01-hito-funcional.md): Ficha de evidencias del Hito 1 (Desarrollo funcional).
- [`docs/ai/AI-02-hito-pruebas-verificacion.md`](docs/ai/AI-02-hito-pruebas-verificacion.md): Ficha de evidencias del Hito 2 (Pruebas y verificación automatizada).
- [`docs/ai/AI-03-hito-mantenimiento-calidad.md`](docs/ai/AI-03-hito-mantenimiento-calidad.md): Ficha de evidencias del Hito 3 (Mantenimiento de la calidad).
- [`AI_USAGE.md`](AI_USAGE.md): Registro global de intervenciones de IA.
- [`AGENTS.md`](AGENTS.md): Instrucciones, arquitectura y restricciones para agentes de desarrollo.
- [Documentación clásica (Google Docs)](https://docs.google.com/document/d/1FZEla-NYI_G19n3oPOwEFRM3KkQtj-83GT4KseIux7Q/edit?usp=sharing)

## Plan de Gestión de Configuración (Contrato Git)

1. **Ramas protegidas:** No se realiza push directo a `main` ni a `develop`.
2. **Trazabilidad:** Todo cambio relevante tiene una Issue asociada en GitHub.
3. **Flujo de trabajo:** Cada tarea se desarrolla en una rama propia (`feat/`, `fix/`, `refactor/`, `test/`, `docs/` o `chore/`) y se integra mediante Pull Request (PR).
4. **Revisión por pares:** Toda PR relevante requiere revisión y aprobación de otro integrante del equipo antes del merge.
5. **Criterio de integración (DoD):** Solo se integra código si `./mvnw clean verify` (`.\mvnw.cmd clean verify`) finaliza con `BUILD SUCCESS` y se cumplen los criterios de aceptación y documentación.
