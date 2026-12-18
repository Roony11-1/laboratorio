# roony-specification

Librería de filtrado dinámico en Java para Spring Boot (**JPA** y **R2DBC**) con dos servicios de ejemplo (`roony-jpa` y `roony-r2dbc`) que comparten la misma base de datos PostgreSQL (`roony_specification`) y el mismo patrón de arquitectura: **repository + service + builder de filtros**.

## Base de datos compartida y orden de arranque

Ambos servicios apuntan exactamente a `roony_specification` en `localhost:5432`, pero **no** ambos crean tablas:

1. Levantar PostgreSQL con la base `roony_specification`.
2. Iniciar **`roony-jpa`** primero (`spring.jpa.hibernate.ddl-auto=update`) para crear y actualizar el esquema (`producto`, `categoria`, etc.).
3. Iniciar **`roony-r2dbc`** en otro puerto (por ejemplo `8081`, con `spring.sql.init.mode=never`) reutilizando ese esquema.

### Configuración

`roony-jpa` (`application.properties`):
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

`roony-r2dbc` (`application.properties`):
```properties
spring.application.name=roony-r2dbc
server.port=8081

spring.r2dbc.url=r2dbc:postgresql://localhost:5432/roony_specification
spring.r2dbc.username=roony
spring.r2dbc.password=roony_dev

spring.sql.init.mode=never
logging.level.org.springframework.r2dbc=DEBUG
```

## Mismo patrón en ambos servicios

| Capa | `roony-jpa` | `roony-r2dbc` |
| :--- | :--- | :--- |
| **Builder de filtros** | `ProductoSpecification` (`FilterSpecificationBuilder`) | `ProductoCriteria` (`R2dbcCriteriaBuilder`) |
| **Service** | `ProductoService` -> `List<Producto>` | `ProductoService` -> `Flux<Producto>` |
| **Repository** | `IProductoRepository` (`JpaSpecificationExecutor`) | `IProductoRepository` (`R2dbcRepository` + `Criteria` / `R2dbcCriteriaExecutor`) |
| **Esquema** | Crea/actualiza tablas (`ddl-auto=update`) | Reutiliza tablas (`init.mode=never`) |
| **Campos** | Soporta navegación/joins (`categoria.nombre`) | Campos/columnas planas (`categoriaId`) |

---

## Comparativa: Spring Data puro vs `roony-specification`

### 1. Spring Data JPA puro (sin `roony-specification`)

Para suplir un endpoint con filtros opcionales (`nombre`, `categoria`, `precioMin`, `precioMax`, `destacado` + base `estado = PUBLICADO` y `stock > 0`), la forma más directa con `Specification<Producto>` sin librería es ir reasignando con `.and(...)` sobre `CriteriaBuilder`:

```java
public static Specification<Producto> filters(
    String nombre,
    String categoria,
    Integer precioMin,
    Integer precioMax,
    Boolean destacado)
{
    Specification<Producto> spec = (root, query, cb) -> cb.and(
        cb.equal(root.get("estado"), EstadoProducto.PUBLICADO),
        cb.greaterThan(root.get("stock"), 0)
    );

    if (nombre != null && !nombre.isBlank())
    {
        spec = spec.and((root, query, cb) ->
            cb.like(cb.lower(root.get("nombre")), "%" + nombre.toLowerCase() + "%"));
    }

    if (categoria != null && !categoria.isBlank())
    {
        spec = spec.and((root, query, cb) ->
            cb.equal(root.get("categoria").get("nombre"), categoria));
    }

    if (precioMin != null && precioMax != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.between(root.get("precio"), precioMin, precioMax));
    }
    else if (precioMin != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.greaterThan(root.get("precio"), precioMin));
    }
    else if (precioMax != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.lessThan(root.get("precio"), precioMax));
    }

    if (destacado != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.equal(root.get("destacado"), destacado));
    }

    return spec;
}
```

### 2. Spring Data R2DBC puro (sin `roony-specification`)

En R2DBC no hay `Specification`, así que la forma más simple es mutar `Criteria` en cascada:

```java
public Criteria filters(
    String nombre,
    Long categoriaId,
    Integer precioMin,
    Integer precioMax,
    Boolean destacado)
{
    Criteria criteria = Criteria.where("estado").is(EstadoProducto.PUBLICADO)
        .and("stock").greaterThan(0);

    if (nombre != null && !nombre.isBlank())
    {
        criteria = criteria.and("nombre").like("%" + nombre + "%").ignoreCase(true);
    }

    if (categoriaId != null)
    {
        criteria = criteria.and("categoria_id").is(categoriaId);
    }

    if (precioMin != null && precioMax != null)
    {
        criteria = criteria.and("precio").between(precioMin, precioMax);
    }
    else if (precioMin != null)
    {
        criteria = criteria.and("precio").greaterThan(precioMin);
    }
    else if (precioMax != null)
    {
        criteria = criteria.and("precio").lessThan(precioMax);
    }

    if (destacado != null)
    {
        criteria = criteria.and("destacado").is(destacado);
    }

    return criteria;
}
```

---

### 3. Con `roony-specification`

#### En `roony-jpa` (`ProductoSpecification.java`)

```java
package io.github.roony11_1.roony_jpa.specification;

import java.util.Objects;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import io.github.roony11_1.roony_jpa.models.EstadoProducto;
import io.github.roony11_1.roony_jpa.models.Producto;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterOperator;
import io.github.roony11_1.specification.spring.FilterSpecificationBuilder;
import io.github.roony11_1.specification.spring.FilterSpecificationBuilderFactory;

@Component
public class ProductoSpecification
{
    private final FilterSpecificationBuilderFactory specifications;

    public ProductoSpecification(FilterSpecificationBuilderFactory specifications)
    {
        this.specifications = specifications;
    }

    private FilterSpecificationBuilder<Producto> baseFilters()
    {
        FilterSpecificationBuilder<Producto> specification = specifications.<Producto>create();

        specification
            .withCondition(new FilterCondition("estado", FilterOperator.EQ, EstadoProducto.PUBLICADO))
            .withCondition(new FilterCondition("stock", FilterOperator.GT, 0));

        return specification;
    }

    public Specification<Producto> filters(
        String nombre,
        String categoria,
        Integer precioMin,
        Integer precioMax,
        Boolean destacado)
    {
        var specification = baseFilters();

        specification
            .withWhen(
                nombre,
                s -> !s.isBlank(),
                value -> new FilterCondition("nombre", FilterOperator.ILIKE, value))
            .withWhen(
                categoria,
                s -> !s.isBlank(),
                value -> new FilterCondition("categoria.nombre", FilterOperator.EQ, value))
            .withWhen(
                precioMin != null && precioMax != null,
                () -> new FilterCondition("precio", FilterOperator.BETWEEN, precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                () -> new FilterCondition("precio", FilterOperator.GT, precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                () -> new FilterCondition("precio", FilterOperator.LT, precioMax))
            .withWhen(
                destacado,
                Objects::nonNull,
                value -> new FilterCondition("destacado", FilterOperator.EQ, value));

        return specification.build();
    }
}
```

#### En `roony-r2dbc` (`ProductoCriteria.java`)

```java
package io.github.roony11_1.roony_r2dbc.criteria;

import java.util.Objects;

import org.springframework.data.relational.core.query.Criteria;
import org.springframework.stereotype.Component;

import io.github.roony11_1.roony_r2dbc.models.EstadoProducto;
import io.github.roony11_1.roony_r2dbc.models.Producto;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.core.filter.FilterOperator;
import io.github.roony11_1.specification.r2dbc.R2dbcCriteriaBuilder;

@Component
public class ProductoCriteria
{
    private R2dbcCriteriaBuilder baseFilters()
    {
        FilterConditions conditions = new FilterConditions();
        conditions.add(new FilterCondition("estado", FilterOperator.EQ, EstadoProducto.PUBLICADO));
        conditions.add(new FilterCondition("stock", FilterOperator.GT, 0));

        return new R2dbcCriteriaBuilder(conditions, Producto.class);
    }

    public Criteria filters(
        String nombre,
        Long categoriaId,
        Integer precioMin,
        Integer precioMax,
        Boolean destacado)
    {
        var criteria = baseFilters();

        criteria
            .withWhen(
                nombre,
                s -> !s.isBlank(),
                value -> new FilterCondition("nombre", FilterOperator.ILIKE, value))
            .withWhen(
                categoriaId,
                Objects::nonNull,
                value -> new FilterCondition("categoriaId", FilterOperator.EQ, value))
            .withWhen(
                precioMin != null && precioMax != null,
                () -> new FilterCondition("precio", FilterOperator.BETWEEN, precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                () -> new FilterCondition("precio", FilterOperator.GT, precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                () -> new FilterCondition("precio", FilterOperator.LT, precioMax))
            .withWhen(
                destacado,
                Objects::nonNull,
                value -> new FilterCondition("destacado", FilterOperator.EQ, value));

        return criteria.build();
    }
}
```

---

## Qué cambia y qué mejora al usar `roony-specification`

* **Una sola forma de escribir filtros en los dos stacks:** en Spring Data puro tienes que aprender y mantener dos APIs distintas (`(root, query, cb) -> cb.like(cb.lower(...))` en JPA vs `Criteria.where(...).like(...).ignoreCase(true)` en R2DBC). Con `roony-specification`, el cuerpo de `filters(...)` es casi un copy-paste entre `roony-jpa` y `roony-r2dbc` usando `withWhen`, `FilterCondition` y `FilterOperator`.
* **Elimina los `if` / `else if` y las reasignaciones mutables:** `spec = spec.and(...)` y `criteria = criteria.and(...)` desaparecen; todo queda en una cadena fluida declarativa.
* **Desacopla el detalle de SQL / `CriteriaBuilder`:**
  * En JPA ya no escribes `cb.lower(...)` + `"%" + x.toLowerCase() + "%"` ni `root.get("categoria").get("nombre")` a mano.
  * En R2DBC ya no tienes que recordar si la columna en SQL es `categoria_id` vs la propiedad Java `categoriaId`: `R2dbcCriteriaBuilder` valida contra `R2dbcMappingContext` y convierte tipos vía `IValueConverter`.
* **Reglas de negocio en un solo lugar:** tanto en `ProductoSpecification` como en `ProductoCriteria`, `baseFilters()` (`estado = PUBLICADO` y `stock > 0`) queda separado de los parámetros opcionales del endpoint.
* **Validación y errores consistentes:** `roony-specification` valida campos vacíos, propiedades anidadas no soportadas en R2DBC y valores nulos/aridad (`BETWEEN` exige dos valores), devolviendo `FilterException` con `FilterErrorCode` en vez de fallar recién al ejecutar SQL.