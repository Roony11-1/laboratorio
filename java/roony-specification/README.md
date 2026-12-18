# roony-specification

Librería de filtrado dinámico en Java para Spring Boot, con soporte para **JPA** y **R2DBC** (`roony-specification-core`, `roony-specification-r2dbc`, etc.).

## Ejemplos incluidos: `roony-jpa` y `roony-r2dbc`

El ecosistema incluye dos aplicaciones Spring Boot que se conectan **exactamente a la misma base de datos PostgreSQL** (`roony_specification`):

* **`roony-jpa`:** servicio síncrono con Spring Data JPA / Hibernate (`spring.jpa.hibernate.ddl-auto=update`). **Debe levantarse primero**, ya que crea y mantiene el esquema de tablas (`producto`, `categoria`, etc.).
* **`roony-r2dbc`:** servicio reactivo con WebFlux + Spring Data R2DBC (`r2dbc:postgresql://...`, `spring.sql.init.mode=never`). Reutiliza el esquema ya creado por `roony-jpa` y ejecuta consultas dinámicas con `R2dbcCriteriaBuilder`.

## Orden de arranque en local

1. Levantar PostgreSQL con la base `roony_specification`.
2. Iniciar **`roony-jpa`** primero para que Hibernate genere/actualice las tablas.
3. Iniciar **`roony-r2dbc`** en un puerto distinto (por ejemplo `server.port=8081`) apuntando a la misma DB.

## En qué cambian `roony-jpa` y `roony-r2dbc`

| Aspecto | `roony-jpa` | `roony-r2dbc` |
| :--- | :--- | :--- |
| **Modelo de ejecución** | Síncrono (Spring MVC + JDBC), devuelve `List<Producto>` | Reactivo (WebFlux + R2DBC), devuelve `Flux<Producto>` |
| **Dueño del esquema** | Crea/actualiza tablas (`spring.jpa.hibernate.ddl-auto=update`) | Reutiliza el esquema ya creado (`spring.sql.init.mode=never`) |
| **Campos y relaciones** | Soporta navegación/joins (`categoria.nombre`) | Trabaja sobre columnas/propiedades planas (`categoriaId`), sin joins automáticos |
| **Traducción de filtros** | Predicados/especificaciones JPA | `Criteria` de Spring Data R2DBC (con `R2dbcMappingContext` y `IValueConverter`) |

## Qué hace cada pieza y cómo simplifica el builder

* **`FilterCondition` y `FilterOperator`:** representan el filtro agnóstico de base de datos y validan su aridad (por ejemplo, `BETWEEN` exige dos valores separados, no una lista).
* **`ProductoSpecification` / `ProductoCriteria`:** concentran las reglas del dominio (`estado = PUBLICADO` y `stock > 0` en `baseFilter()`, más filtros opcionales).
* **`R2dbcCriteriaBuilder`:** recorre el árbol `FilterExpression` (`Condition`, `And`, `Or`, `Not`), propaga la negación, convierte tipos y construye el `Criteria` final.
* **Simplificación del builder:**
  * Menos `if` repetitivos con `withWhen(...)` (chequeo de nulos, predicado y condición en una cadena fluida).
  * Composición reutilizable con `withGroup(...)` y `resolveEffectiveExpression()`.
  * Misma mentalidad entre módulos aunque cambie la capa de ejecución.

## Configuración compartida

### `roony-jpa`

```properties
spring.application.name=roony-jpa

spring.datasource.url=jdbc:postgresql://localhost:5432/roony_specification
spring.datasource.username=roony
spring.datasource.password=roony_dev
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update