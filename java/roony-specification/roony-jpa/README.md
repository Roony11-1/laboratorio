# roony-jpa — filtrado dinámico con Spring Data JPA

Servicio Spring MVC + JPA que expone `GET /api/v1/productos` con filtros dinámicos opcionales, implementado con la librería **`io.github.roony11-1:roony-specification-spring:2.5.0`**.

Este documento muestra las dos formas de implementar **el mismo endpoint**: primero con Spring Data JPA puro (sin la librería) y después con `roony-specification`, y cierra con qué se gana a cambio. El código «con librería» es el que está versionado en [`ProductoSpecification.java`](src/main/java/io/github/roony11_1/roony_jpa/specification/ProductoSpecification.java); el «sin librería» es la reconstrucción equivalente usando solo `Specification` + `CriteriaBuilder`.

## Stack y versiones

| Componente | Versión usada |
| :--- | :--- |
| Java | 21 |
| Spring Boot (parent en `pom.xml`) | 4.2.1 |
| `io.github.roony11-1:roony-specification-spring` | **2.5.0** |
| └ `roony-specification-jpa` (transitiva) | 2.5.0 |
| └ `roony-specification-core` (transitiva) | 2.4.0 |
| Web | `spring-boot-starter-webmvc` (`8080` por defecto) |
| Datos | `spring-boot-starter-data-jpa` + PostgreSQL JDBC |

Dependencia declarada en [`pom.xml`](pom.xml):

```xml
<dependency>
    <groupId>io.github.roony11-1</groupId>
    <artifactId>roony-specification-spring</artifactId>
    <version>2.5.0</version>
</dependency>
```

> Nota de API: el core 2.4.0 añade una **capa fluida de alto nivel en el builder** (`equalTo`, `iLike`, `between`, `greaterThanOrEqualTo`, ...), el overload compacto `withWhen(valor, (b, valor) -> ...)` y la allowlist automática al pasar la clase de entidad (`specifications.create(Producto.class)`): política `STRICT` por defecto, `@FilterMode`/`@NotFilterable` y override `.policy(FilterPolicy)`; `withFilterable(Producto.class)` quedó deprecado (`@Deprecated(forRemoval = true)`) y sigue funcionando. Por eso `ProductoSpecification` **no** construye `FilterCondition` a mano ni usa `FilterOperator` directamente; `withCondition(...)` sigue disponible. El proyecto hermano [`roony-r2dbc`](../roony-r2dbc/README.md) usa el mismo core 2.4.0 (artefacto `roony-specification-r2dbc:2.4.0`) y la misma API del builder.

## El requisito: un endpoint, filtros opcionales

`GET /api/v1/productos` acepta estos query params (todos opcionales, ver `ProductoController`):

| Parámetro | Tipo | Condición que genera |
| :--- | :--- | :--- |
| — (siempre) | — | `estado = PUBLICADO` **y** `stock > 0` (regla de negocio base) |
| `nombre` | `String` | `nombre` contiene el texto sin distinguir mayúsculas (`ILIKE`) |
| `categoria` | `String` | `categoria.nombre = valor` (navega la relación `@ManyToOne`) |
| `precioMin` + `precioMax` | `Integer` | `precio BETWEEN min AND max` (ambos extremos inclusivos) |
| `precioMin` solo | `Integer` | `precio >= precioMin` (inclusivo) |
| `precioMax` solo | `Integer` | `precio <= precioMax` (inclusivo) |
| `destacado` | `Boolean` | `destacado = valor` |

## Cómo se haría sin la librería (Spring Data JPA puro)

Con `Specification<Producto>` alcanza, pero hay que escribir a mano cada guarda (`if != null`), cada reasignación `spec = spec.and(...)` y cada detalle de `CriteriaBuilder`:

```java
public static Specification<Producto> filters(
    String nombre,
    String categoria,
    Integer precioMin,
    Integer precioMax,
    Boolean destacado)
{
    // Base de negocio: siempre PUBLICADO y con stock
    Specification<Producto> spec = (root, query, cb) -> cb.and(
        cb.equal(root.get("estado"), EstadoProducto.PUBLICADO),
        cb.greaterThan(root.get("stock"), 0));

    // nombre: "contiene, sin importar mayúsculas" hay que armarlo a mano
    if (nombre != null && !nombre.isBlank())
    {
        spec = spec.and((root, query, cb) ->
            cb.like(cb.lower(root.get("nombre")), "%" + nombre.toLowerCase() + "%"));
    }

    // categoria: navegar la relación campo por campo
    if (categoria != null && !categoria.isBlank())
    {
        spec = spec.and((root, query, cb) ->
            cb.equal(root.get("categoria").get("nombre"), categoria));
    }

    // precio: las tres ramas (ambos / solo min / solo max) a mano
    if (precioMin != null && precioMax != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.between(root.get("precio"), precioMin, precioMax));
    }
    else if (precioMin != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.greaterThanOrEqualTo(root.get("precio"), precioMin));
    }
    else if (precioMax != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.lessThanOrEqualTo(root.get("precio"), precioMax));
    }

    if (destacado != null)
    {
        spec = spec.and((root, query, cb) ->
            cb.equal(root.get("destacado"), destacado));
    }

    return spec;
}
```

Lo que hay que mantener y repetir por cada endpoint nuevo: las guardas de nulidad/vacío, el patrón de `%...%` + `lower(...)` para el `ILIKE`, la navegación `root.get(...).get(...)` para relaciones, y la combinatoria de ramas `if/else if` del rango de precio.

## Con `roony-specification` (el código real del proyecto)

[`ProductoSpecification.java`](src/main/java/io/github/roony11_1/roony_jpa/specification/ProductoSpecification.java):

```java
package io.github.roony11_1.roony_jpa.specification;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import io.github.roony11_1.roony_jpa.models.EstadoProducto;
import io.github.roony11_1.roony_jpa.models.Producto;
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
        // Seguridad (allowlist): la clase de entidad se pasa directa a la
        // factoria; el builder aplica STRICT por defecto y solo los campos
        // con @Filterable en el modelo son filtrables.
        return specifications.create(Producto.class)
            .equalTo("estado", EstadoProducto.PUBLICADO)
            .greaterThan("stock", 0);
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
            .withWhen(nombre, (b, value) -> b.iLike("nombre", value))
            .withWhen(categoria, (b, value) -> b.equalTo("categoria.nombre", value))
            .withWhen(
                precioMin != null && precioMax != null,
                b -> b.between("precio", precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                b -> b.greaterThanOrEqualTo("precio", precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                b -> b.lessThanOrEqualTo("precio", precioMax))
            .withWhen(destacado, (b, value) -> b.equalTo("destacado", value));

        return specification.build();
    }

    /**
     * Filtro generico por campo+valor, pensado para demostrar la allowlist:
     * un campo permitido (p. ej. "nombre") construye la Specification; uno
     * no declarado con @Filterable (p. ej. "sku" o "descripcion") es
     * rechazado al construir con FilterException INVALID_FIELD.
     */
    public Specification<Producto> byField(String field, Object value)
    {
        return baseFilters()
            .equalTo(field, value)
            .build();
    }
}
```

El `service` no cambia de forma respecto de la versión sin librería —sigue llamando a `productoRepository.findAll(spec)` sobre un repository que extiende `JpaSpecificationExecutor`—; lo que cambia es **quién construye la `Specification`** y con qué sintaxis:

```java
// ProductoService / IProductoRepository: igual en las dos variantes
public List<Producto> findAll(String nombre, String categoria, Integer precioMin, Integer precioMax, Boolean destacado)
{
    return productoRepository.findAll(
        productoSpecification.filters(nombre, categoria, precioMin, precioMax, destacado));
}

public interface IProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto> { }
```

## Qué ganamos

| Aspecto | Sin la librería | Con `roony-specification-spring:2.5.0` |
| :--- | :--- | :--- |
| Guardas opcionales | Un `if` (o `else if`) por filtro, con reasignación `spec = spec.and(...)` | Una línea `withWhen(valor, (b, v) -> ...)` por filtro (omite `null` y `String` en blanco) |
| `ILIKE` de `nombre` | `cb.like(cb.lower(root.get("nombre")), "%" + nombre.toLowerCase() + "%")` | `b.iLike("nombre", value)` — el `%...%` y el case-insensitive los resuelve el adaptador |
| Join por categoría | `root.get("categoria").get("nombre")` | `"categoria.nombre"` como ruta en una sola condición |
| Rango de precio | Rama `if/else if/else` con tres `cb.*` distintos | Tres `withWhen` declarativos (`between` / `greaterThanOrEqualTo` / `lessThanOrEqualTo`) |
| Reglas base | Mezcladas en la construcción inicial de la `Specification` | Aisladas en `baseFilters()`, reutilizables y legibles como regla de negocio |
| Errores de filtro | Explotan al ejecutar la query (propiedad inexistente, etc.) | `FilterException` con `FilterErrorCode` (`INVALID_FIELD`, `MISSING_VALUE`, `INVALID_ARITY` para un `BETWEEN` sin segundo valor, …) al construir |
| Mismo vocabulario que R2DBC | No: allá es `Criteria.where(...).and(...)` | Sí: el mismo builder fluido (`equalTo`, `iLike`, `between`, `withWhen`) + `build()` en ambos proyectos (ver [`roony-r2dbc`](../roony-r2dbc/README.md)) |

### Qué no ganamos

- La librería **no reemplaza** a `JpaSpecificationExecutor` ni al `repository.findAll(spec)`: sigue haciendo falta declarar el repository y ejecutar la `Specification` que devuelve `build()`.
- **Sin paginación ni orden** en este ejemplo: `filters(...)` no recibe `Pageable` ni criterios de orden.
- La capa fluida de alto nivel (`equalTo`, `iLike`, `between`, `withWhen`, ...), el constructor/factoría con la clase de entidad y `policy(FilterPolicy)` requieren el core 2.4.0 (el que traen `spring:2.5.0` y `r2dbc:2.4.0`); con cores anteriores hay que construir `FilterCondition.where(campo)...` o `new FilterCondition(campo, FilterOperator.X, valor)` y pasar `FilterableFields.of(Producto.class)` por `withFilterable(FilterableFields)`.

## Seguridad: la allowlist y qué pasa si no se configura

`ProductoController` expone además `GET /api/v1/productos/generico?campo=…&valor=…` (vía `ProductoSpecification.byField`) para demostrar la allowlist:

- `campo=nombre` → `200`: `nombre` está anotado con `@Filterable`.
- `campo=sku` → **`400` con `code=INVALID_FIELD`**: `sku` existe en la entidad pero no está anotado; la `Specification` ni se construye (ver `ProductoSpecificationSecurityTest`).

Si el código **no** pasara `Producto.class` a `specifications.create(Producto.class)` (ni una allowlist explícita), el builder aceptaría `sku` sin problema: por eso en este ejemplo la allowlist se configura siempre en `baseFilters()`. El test `sinConfigurarLaSeguridad…_advertencia` documenta ese riesgo.

## Arquitectura del proyecto

| Archivo | Rol |
| :--- | :--- |
| `controller/ProductoController.java` | `GET /api/v1/productos` → `ResponseEntity<List<Producto>>` |
| `service/ProductoService.java` | Delega en `ProductoSpecification` + `IProductoRepository` |
| `specification/ProductoSpecification.java` | **El builder de filtros** (`baseFilters()` + `filters(...)` con `withWhen`) |
| `repository/IProductoRepository.java` | `JpaRepository` + `JpaSpecificationExecutor<Producto>` |
| `models/Producto.java` / `Categoria.java` / `EstadoProducto.java` | Entidades JPA; `Producto.categoria` es `@ManyToOne` (por eso `categoria.nombre` navega) |
| `config/DataSeeder.java` | Siembra 5 categorías y 18 productos **solo si la tabla `categoria` está vacía** |

## Cómo correrlo

Requiere PostgreSQL levantado (este proyecto lo crea y siembra; el R2DBC depende de esto):

```powershell
cd ..                       # raíz del laboratorio
docker compose up -d        # PostgreSQL 18 en localhost:5432

cd roony-jpa
.\mvnw spring-boot:run      # http://localhost:8080
```

Configuración (`application.properties`): datasource JDBC a `roony_specification` con usuario `roony`/`roony_dev` y `spring.jpa.hibernate.ddl-auto=update` (crea/actualiza el esquema al arrancar).

## Probar

Con [`filtros-jpa.http`](../filtros-jpa.http) (VS Code REST Client) o por terminal:

```powershell
curl "http://localhost:8080/api/v1/productos?nombre=notebook"
curl "http://localhost:8080/api/v1/productos?categoria=Audio&destacado=true"
curl "http://localhost:8080/api/v1/productos?precioMin=40000&precioMax=100000"
```

La respuesta siempre excluye los productos sembrados en `BORRADOR` (Notebook HP Pavilion), `AGOTADO` con `stock = 0` (Mini PC Intel NUC, Mousepad XL, …) y `ARCHIVADO` (Audífonos antiguos), por la regla base de `baseFilters()`.
