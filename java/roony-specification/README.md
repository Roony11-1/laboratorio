# roony-specification

Laboratorio que compara **filtrado dinámico con Spring Data puro** frente a **filtrado dinámico con la librería `roony-specification`**, en los dos stacks de Spring Boot:

| Proyecto | Stack | Patrón de filtro | Versión de la librería |
| :--- | :--- | :--- | :--- |
| [`roony-jpa`](roony-jpa/README.md) | Spring MVC + Spring Data JPA (bloqueante) | `ProductoSpecification` → `Specification<Producto>` | `io.github.roony11-1:roony-specification-spring:2.5.0` |
| [`roony-r2dbc`](roony-r2dbc/README.md) | Spring WebFlux + Spring Data R2DBC (reactivo) | `ProductoCriteria` → `Criteria` | `io.github.roony11-1:roony-specification-r2dbc:2.4.0` |

El ejemplo es el mismo en ambos: un endpoint `GET /api/v1/productos` con filtros opcionales (`nombre`, categoría, `precioMin`, `precioMax`, `destacado`) más dos reglas de negocio que siempre aplican (`estado = PUBLICADO` y `stock > 0`). La documentación completa —**cómo se haría sin la librería, cómo queda con la librería y qué se gana a cambio**— está en el README de cada proyecto:

- 📘 [`roony-jpa/README.md`](roony-jpa/README.md) — comparativa JPA: `CriteriaBuilder` a mano vs `FilterSpecificationBuilder`.
- 📘 [`roony-r2dbc/README.md`](roony-r2dbc/README.md) — comparativa R2DBC: `Criteria` mutable a mano vs `R2dbcCriteriaBuilder`.

## Versiones usadas (verificadas contra cada `pom.xml`)

| Componente | `roony-jpa` | `roony-r2dbc` |
| :--- | :--- | :--- |
| Java | 21 | 21 |
| Spring Boot (parent) | 4.2.1 | 4.2.1 |
| Dependencia roony | `roony-specification-spring` **2.5.0** | `roony-specification-r2dbc` **2.4.0** |
| Transitivas roony (según el POM publicado de cada artefacto) | `roony-specification-jpa` 2.5.0 → `roony-specification-core` 2.4.0 | `roony-specification-core` 2.4.0 |
| Web | `spring-boot-starter-webmvc` | `spring-boot-starter-webflux` |
| Datos | `spring-boot-starter-data-jpa` + driver JDBC PostgreSQL | `spring-boot-starter-data-r2dbc` + `r2dbc-postgresql` |
| Puerto por defecto | `8080` | `8080` (ver nota de puertos abajo) |

> ℹ️ Ambos proyectos usan ahora el **core 2.4.0** y la **misma capa fluida de alto nivel** (`builder.equalTo(...)`, `iLike(...)`, `between(...)`, `withWhen(valor, (b, valor) -> ...)`) más la **allowlist automática** al pasar la clase de entidad directa al builder o a la factoría (`create(Producto.class)`, `new R2dbcCriteriaBuilder(..., Producto.class)`): política `STRICT` por defecto (`@FilterMode`/`@NotFilterable`, override `.policy(FilterPolicy)`), con `withFilterable(Producto.class)` deprecado (`@Deprecated(forRemoval = true)`) pero todavía funcional. `withCondition(FilterCondition.where(...))` sigue disponible. Los artefactos de cada stack mantienen su propio versionado (Spring/JPA en 2.5.0, R2DBC en 2.4.0), pero comparten core y API del builder.

## Base de datos compartida y orden de arranque

Ambos servicios apuntan a la misma base PostgreSQL (`roony_specification` en `localhost:5432`, credenciales `roony` / `roony_dev`), pero **solo `roony-jpa` crea el esquema**:

1. Levantar PostgreSQL: `docker compose up -d` (imagen `postgres:18`, ver [`docker-compose.yml`](docker-compose.yml)).
2. Iniciar **`roony-jpa`** primero (`spring.jpa.hibernate.ddl-auto=update`): crea las tablas `producto` y `categoria` y las siembra si están vacías (ver `DataSeeder`).
3. Iniciar **`roony-r2dbc`** después, reutilizando ese esquema (`spring.sql.init.mode=never`): **no crea tablas ni siembra datos**, solo consulta.

> **Puertos:** `roony-r2dbc` no define `server.port` en su `application.properties`, así que por defecto también escucha en `8080`. Para correr los dos a la vez, arrancá R2DBC con otro puerto, por ejemplo `--server.port=8081` (o `.\mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081`).

### Configuración efectiva

`roony-jpa` (`src/main/resources/application.properties`):

```properties
spring.application.name=roony-jpa

spring.datasource.url=jdbc:postgresql://localhost:5432/roony_specification
spring.datasource.username=roony
spring.datasource.password=roony_dev
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

`roony-r2dbc` (`src/main/resources/application.properties`):

```properties
spring.application.name=roony-r2dbc

spring.r2dbc.url=r2dbc:postgresql://localhost:5432/roony_specification
spring.r2dbc.username=roony
spring.r2dbc.password=roony_dev

spring.sql.init.mode=never
logging.level.org.springframework.r2dbc=DEBUG
```

## Mismo patrón, distinta API nativa

| Capa | `roony-jpa` | `roony-r2dbc` |
| :--- | :--- | :--- |
| Builder de filtros | `ProductoSpecification` (`FilterSpecificationBuilder` + factory inyectada) | `ProductoCriteria` (`R2dbcCriteriaBuilder` instanciado con `Producto.class`) |
| Service | `ProductoService` → `List<Producto>` | `ProductoService` → `Flux<Producto>` vía `R2dbcEntityTemplate` |
| Repository | `IProductoRepository` (`JpaRepository` + `JpaSpecificationExecutor`) | `IProductoRepository` (`R2dbcRepository`, declarado pero **no usado** por el `findAll` filtrado, que usa el template) |
| Esquema | Crea/actualiza tablas (`ddl-auto=update`) + siembra | Reutiliza tablas (`init.mode=never`), sin siembra |
| Categoría | Navegable: `categoria.nombre` (join implícito de JPA) | Plana: `categoriaId` → columna `categoria_id` (R2DBC no navega relaciones) |
| Rango de precio de un solo extremo | Inclusivo: `>= precioMin`, `<= precioMax` | Exclusivo: `> precioMin`, `< precioMax` |

La última fila es una **diferencia semántica real entre los dos proyectos** (no de la librería): en el borde, `?precioMin=100000` incluye los productos de $100.000 en JPA pero los excluye en R2DBC. Está señalada en cada README para que nadie la descubra por accidente.

## Sin librería vs con librería: resumen

El detalle paso a paso, con el código completo de las dos variantes, vive en cada proyecto. La idea central:

**Sin `roony-specification`** hay que escribir, por cada stack, la lógica imperativa de "si el parámetro viene, agrego la condición" reasignando sobre la API nativa:

```java
// JPA puro: reasignar la Specification por cada filtro presente
spec = spec.and((root, query, cb) ->
    cb.like(cb.lower(root.get("nombre")), "%" + nombre.toLowerCase() + "%"));

// R2DBC puro: mutar el Criteria en cascada, acordándose del nombre de columna SQL
criteria = criteria.and("categoria_id").is(categoriaId);
```

**Con `roony-specification`** los dos proyectos comparten el mismo vocabulario declarativo —el builder fluido (`equalTo`, `iLike`, `between`, `withWhen`, ...) y su allowlist automática al pasar la clase de entidad (`create(Producto.class)`, constructor con `Producto.class`)— y el cuerpo de `filters(...)` queda casi idéntico entre JPA y R2DBC (ver los dos READMEs de proyecto para el código exacto de cada versión).

### Qué ganamos

| Ganancia | Sin librería | Con `roony-specification` |
| :--- | :--- | :--- |
| Un solo vocabulario para JPA y R2DBC | Dos APIs distintas: lambdas `(root, query, cb) -> ...` vs `Criteria.where(...).and(...)` | El mismo builder fluido (`equalTo`, `iLike`, `between`, `withWhen`) en ambos; el método `filters(...)` se copia casi literal entre proyectos |
| Condiciones opcionales | `if` / `else if` + reasignación mutable (`spec = spec.and(...)`, `criteria = criteria.and(...)`) | Cadena fluida y declarativa: `withWhen(valor, (b, valor) -> ...)` (omite `null` y `String` en blanco) |
| Detalle SQL / `CriteriaBuilder` | A mano: `cb.lower(...)` + `"%" + x.toLowerCase() + "%"`, `root.get("categoria").get("nombre")`, `categoria_id` vs `categoriaId` | Expresado como datos: `"nombre"` + `ILIKE`, `"categoria.nombre"`, `"categoriaId"`; el adaptador traduce a cada API |
| Reglas de negocio base | Mezcladas con la construcción del filtro inicial | Aisladas en `baseFilters()` (`estado = PUBLICADO`, `stock > 0`), separadas de los parámetros opcionales |
| Validación de filtros | Recién al ejecutar SQL (campo inexistente, aridad de `BETWEEN`, etc.) | Al construir: la librería lanza `FilterException` con un `FilterErrorCode` estable (`INVALID_FIELD`, `MISSING_VALUE`, `INVALID_ARITY`, …) |
| Conversión de valores (R2DBC) | Tal cual llega el parámetro | El builder resuelve el tipo Java de la propiedad vía el mapping context y convierte con `IValueConverter` antes de armar el `Criteria` |
| Campos anidados (R2DBC) | Fallaría al ejecutar la query | Rechazo explícito y temprano: `FilterException`/`INVALID_FIELD` para cualquier campo con `.` |

### Qué **no** ganamos (límites honestos del laboratorio)

- **No reemplaza a Spring Data:** igual hay que exponer el `JpaSpecificationExecutor` / el `R2dbcEntityTemplate`, seguir usando `Specification`/`Criteria` como destino y mapear cada parámetro a un campo.
- **No agrega paginación ni ordenamiento** en estos ejemplos: ninguno de los dos `filters(...)` recibe `Pageable` ni criterios de orden.
- **No unifica el versionado de artefactos por sí solo:** JPA/Spring van en 2.5.0 y R2DBC en 2.4.0, aunque ambos comparten el core 2.4.0 y la misma API fluida del builder.
- **No habilita joins en R2DBC:** `categoria.nombre` funciona en JPA; en R2DBC el campo debe ser plano (`categoriaId`) y uno anidado es rechazado con error tipado.

## Seguridad (allowlist): qué pasa si no se configura

Ambos ejemplos configuran la allowlist **siempre**: los campos filtrables están anotados con `@Filterable` en el modelo (`nombre`, `precio`, `stock`, `destacado`, `estado` y la categoría; `sku` y `descripcion` quedan fuera a propósito) y el builder recibe la **clase de entidad directa** en ambos proyectos (`specifications.create(Producto.class)` en JPA, `new R2dbcCriteriaBuilder(..., Producto.class)` en R2DBC), lo que activa la política `STRICT` por defecto; `withFilterable(Clase.class)` sigue disponible pero deprecado (`@Deprecated(forRemoval = true)`).

El endpoint de demostración `GET /api/v1/productos/generico?campo=…&valor=…` muestra las dos caras:

| Request | Resultado | Por qué |
| :--- | :--- | :--- |
| `/generico?campo=nombre&valor=notebook` | `200` con productos | `nombre` está anotado con `@Filterable` |
| `/generico?campo=sku&valor=COMP-001` | **`400 INVALID_FIELD`** (debe fallar) | `sku` existe en la entidad pero **no** está anotado: la allowlist lo rechaza al construir la `Specification`/`Criteria`, sin tocar la base |

Si el desarrollador **no** pasara `Producto.class` al builder/factoría (ni una allowlist explícita), el builder aceptaría cualquier campo, incluido `sku`: el filtro "pasaría" en vez de fallar. Por eso la configuración es obligatoria en estos ejemplos, y hay tests que lo demuestran en ambos proyectos (`ProductoSpecificationSecurityTest`, `ProductoCriteriaSecurityTest`, incluido el caso `sinConfigurarLaSeguridad…_advertencia`).

## Operadores (`FilterOperator`, core 2.4.0)

| Operador | Aridad | Significado | En este laboratorio |
| :--- | :---: | :--- | :--- |
| `EQ` | 1 | igual a | `estado`, `categoria.*`, `destacado` |
| `NE` | 1 | distinto de | — |
| `LIKE` | 1 | contiene (sensible a mayúsculas) | — |
| `ILIKE` | 1 | contiene sin distinguir mayúsculas | `nombre` |
| `GT` / `GTE` | 1 | mayor / mayor o igual que | `stock > 0`; `precioMin` en R2DBC (`GT`) y JPA (`GTE`) |
| `LT` / `LTE` | 1 | menor / menor o igual que | `precioMax` en R2DBC (`LT`) y JPA (`LTE`) |
| `IN` | 1 (colección) | pertenece a un conjunto | — |
| `BETWEEN` | 2 | entre mínimo y máximo inclusive | `precioMin` + `precioMax` juntos |
| `IS_NULL` / `IS_NOT_NULL` | 0 | es nulo / no es nulo | — |

## Cómo ejecutar

```powershell
# 1) PostgreSQL
docker compose up -d

# 2) JPA primero (crea el esquema y siembra): http://localhost:8080
cd roony-jpa
.\mvnw spring-boot:run

# 3) R2DBC después, en otro puerto: http://localhost:8081
cd ..\roony-r2dbc
.\mvnw spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

## Probar los filtros

- [`filtros-jpa.http`](filtros-jpa.http) — ejemplos contra JPA (`http://localhost:8080/api/v1/productos`), p. ej. `?nombre=notebook`, `?categoria=Audio`, `?precioMin=40000&precioMax=100000`, `?destacado=true`.
- [`filtros-r2dbc.http`](filtros-r2dbc.http) — los equivalentes contra R2DBC (`http://localhost:8081/...`), con `categoriaId` numérico en vez de nombre de categoría.

En ambos casos, recordá que la respuesta **nunca** incluye productos en `BORRADOR`, `AGOTADO` ni `ARCHIVADO`, ni con `stock = 0`: es la regla base de `baseFilters()` (ver los datos de ejemplo en `DataSeeder`, solo en `roony-jpa`).

## Estructura del laboratorio

```
roony-specification/
├── README.md              ← este documento (índice + comparativa general)
├── docker-compose.yml     ← PostgreSQL 18 (base roony_specification)
├── filtros-jpa.http       ← requests de ejemplo contra roony-jpa
├── filtros-r2dbc.http     ← requests de ejemplo contra roony-r2dbc
├── roony-jpa/
│   ├── README.md          ← doc del proyecto JPA: sin librería vs con librería
│   ├── pom.xml            ← roony-specification-spring 2.5.0
│   └── src/main/java/.../specification/ProductoSpecification.java
└── roony-r2dbc/
    ├── README.md          ← doc del proyecto R2DBC: sin librería vs con librería
    ├── pom.xml            ← roony-specification-r2dbc 2.4.0
    └── src/main/java/.../criteria/ProductoCriteria.java
```
