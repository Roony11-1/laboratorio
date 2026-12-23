# roony-r2dbc — filtrado dinámico con Spring Data R2DBC

Servicio Spring WebFlux + R2DBC que expone `GET /api/v1/productos` con filtros dinámicos opcionales, implementado con la librería **`io.github.roony11-1:roony-specification-r2dbc:2.4.0`**.

Este documento muestra las dos formas de implementar **el mismo endpoint**: primero con Spring Data R2DBC puro (sin la librería, mutando `Criteria` a mano) y después con `roony-specification`, y cierra con qué se gana a cambio. El código «con librería» es el que está versionado en [`ProductoCriteria.java`](src/main/java/io/github/roony11_1/roony_r2dbc/criteria/ProductoCriteria.java); el «sin librería» es la reconstrucción equivalente usando solo `Criteria`.

## Stack y versiones

| Componente | Versión usada |
| :--- | :--- |
| Java | 21 |
| Spring Boot (parent en `pom.xml`) | 4.2.1 |
| `io.github.roony11-1:roony-specification-r2dbc` | **2.4.0** |
| └ `roony-specification-core` (transitiva) | 2.4.0 |
| Web | `spring-boot-starter-webflux` (reactivo, `Flux<Producto>`) |
| Datos | `spring-boot-starter-data-r2dbc` + `r2dbc-postgresql` |

Dependencia declarada en [`pom.xml`](pom.xml):

```xml
<dependency>
    <groupId>io.github.roony11-1</groupId>
    <artifactId>roony-specification-r2dbc</artifactId>
    <version>2.4.0</version>
</dependency>
```

> Nota de API: este proyecto usa ahora el **core 2.4.0** (el mismo que trae `roony-specification-spring:2.5.0` en el proyecto JPA), así que `ProductoCriteria` usa la **capa fluida de alto nivel del builder** (`equalTo`, `iLike`, `between`, `greaterThan`, `lessThan`, `withWhen` compacto) y la **allowlist automática** al pasar la clase de entidad en el constructor (`new R2dbcCriteriaBuilder(new FilterConditions(), Producto.class)`): política `STRICT` por defecto, `@FilterMode`/`@NotFilterable` y override `.policy(FilterPolicy)`; `withFilterable(Producto.class)` quedó deprecado (`@Deprecated(forRemoval = true)`) y sigue funcionando. Ambos proyectos comparten la misma API y el mismo vocabulario; `withCondition(FilterCondition.where(...))` sigue disponible.

## El requisito: un endpoint, filtros opcionales

`GET /api/v1/productos` acepta estos query params (todos opcionales, ver `ProductoController`):

| Parámetro | Tipo | Condición que genera |
| :--- | :--- | :--- |
| — (siempre) | — | `estado = PUBLICADO` **y** `stock > 0` (regla de negocio base) |
| `nombre` | `String` | `nombre` contiene el texto sin distinguir mayúsculas (`ILIKE`) |
| `categoriaId` | `Long` | columna `categoria_id = valor` (propiedad Java `categoriaId`; sin navegación de relaciones) |
| `precioMin` + `precioMax` | `Integer` | `precio BETWEEN min AND max` (inclusive) |
| `precioMin` solo | `Integer` | `precio > precioMin` (**exclusivo**; difiere de JPA, ver abajo) |
| `precioMax` solo | `Integer` | `precio < precioMax` (**exclusivo**; difiere de JPA) |
| `destacado` | `Boolean` | `destacado = valor` |

> ⚠️ Diferencia semántica con [`roony-jpa`](../roony-jpa/README.md): allá `precioMin`/`precioMax` solos son **inclusivos** (`>=` / `<=`, `greaterThanOrEqualTo`/`lessThanOrEqualTo`); acá el código versionado usa `GT`/`LT` (**exclusivos**). En el borde (precio exactamente igual al límite) los dos servicios devuelven distinto. Queda documentado tal cual está en el código de cada proyecto.

## Cómo se haría sin la librería (Spring Data R2DBC puro)

R2DBC no tiene `Specification`: la forma directa es partir de un `Criteria` base y mutarlo con `.and(...)` por cada parámetro presente, acordándose de los nombres de **columna SQL** (`categoria_id`, no `categoriaId`):

```java
public Criteria filters(
    String nombre,
    Long categoriaId,
    Integer precioMin,
    Integer precioMax,
    Boolean destacado)
{
    // Base de negocio: siempre PUBLICADO y con stock
    Criteria criteria = Criteria.where("estado").is(EstadoProducto.PUBLICADO)
        .and("stock").greaterThan(0);

    if (nombre != null && !nombre.isBlank())
    {
        criteria = criteria.and("nombre").like("%" + nombre + "%").ignoreCase(true);
    }

    // Ojo: acá va el nombre de la COLUMNA (categoria_id), no el de la propiedad Java
    if (categoriaId != null)
    {
        criteria = criteria.and("categoria_id").is(categoriaId);
    }

    // precio: las tres ramas (ambos / solo min / solo max) a mano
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

Lo que hay que mantener por cada endpoint nuevo: las guardas de nulidad/vacío, el patrón `%...%` + `ignoreCase(true)` para el `ILIKE`, el nombre de columna SQL de cada campo, y la combinatoria de ramas del rango de precio. Además, un campo mal escrito recién se detecta al ejecutar la query.

## Con `roony-specification` (el código real del proyecto)

[`ProductoCriteria.java`](src/main/java/io/github/roony11_1/roony_r2dbc/criteria/ProductoCriteria.java):

```java
package io.github.roony11_1.roony_r2dbc.criteria;

import org.springframework.data.relational.core.query.Criteria;
import org.springframework.stereotype.Component;

import io.github.roony11_1.roony_r2dbc.models.EstadoProducto;
import io.github.roony11_1.roony_r2dbc.models.Producto;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.r2dbc.R2dbcCriteriaBuilder;

@Component
public class ProductoCriteria
{
    private R2dbcCriteriaBuilder baseFilters()
    {
        // Seguridad (allowlist): la clase de entidad se pasa en el
        // constructor; el builder aplica STRICT por defecto y solo los campos
        // con @Filterable en el modelo son filtrables.
        return new R2dbcCriteriaBuilder(new FilterConditions(), Producto.class)
            .equalTo("estado", EstadoProducto.PUBLICADO)
            .greaterThan("stock", 0);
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
            .withWhen(nombre, (b, value) -> b.iLike("nombre", value))
            .withWhen(categoriaId, (b, value) -> b.equalTo("categoriaId", value))
            .withWhen(
                precioMin != null && precioMax != null,
                b -> b.between("precio", precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                b -> b.greaterThan("precio", precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                b -> b.lessThan("precio", precioMax))
            .withWhen(destacado, (b, value) -> b.equalTo("destacado", value));

        return criteria.build();
    }

    /**
     * Filtro generico por campo+valor, pensado para demostrar la allowlist:
     * un campo permitido (p. ej. "nombre") construye el Criteria; uno no
     * declarado con @Filterable (p. ej. "sku" o "descripcion") es rechazado
     * al construir con FilterException INVALID_FIELD.
     */
    public Criteria byField(String field, Object value)
    {
        return baseFilters()
            .equalTo(field, value)
            .build();
    }
}
```

El `service` ejecuta el `Criteria` resultante con `R2dbcEntityTemplate` —eso no lo cambia la librería—:

```java
// ProductoService: igual en las dos variantes
public Flux<Producto> findAll(
    String nombre, Long categoriaId, Integer precioMin, Integer precioMax, Boolean destacado)
{
    Criteria criteria = productoCriteria.filters(nombre, categoriaId, precioMin, precioMax, destacado);
    return template.select(Query.query(criteria), Producto.class);
}
```

> Nota: `IProductoRepository` (`R2dbcRepository<Producto, Long>` con `findByCategoriaId`) está declarado en el proyecto, pero el `findAll` filtrado **no lo usa**: consulta vía `R2dbcEntityTemplate`, porque `R2dbcRepository` no expone un `findAll(Criteria)`.

## Qué ganamos

| Aspecto | Sin la librería | Con `roony-specification-r2dbc:2.4.0` |
| :--- | :--- | :--- |
| Guardas opcionales | Un `if` (o `else if`) por filtro, con reasignación `criteria = criteria.and(...)` | Una línea `withWhen(valor, (b, v) -> ...)` por filtro (omite `null` y `String` en blanco) |
| `ILIKE` de `nombre` | `.like("%" + nombre + "%").ignoreCase(true)` a mano | `b.iLike("nombre", value)`: el builder agrega el `%...%` y el `ignoreCase` |
| Categoría | Nombre de **columna** SQL: `criteria.and("categoria_id")...` | Nombre de **propiedad Java**: `"categoriaId"`; el builder lo valida contra el mapping de `Producto.class` |
| Rango de precio | Rama `if/else if/else` con `between`/`greaterThan`/`lessThan` | Tres `withWhen` declarativos (`between` / `greaterThan` / `lessThan`) |
| Reglas base | Mezcladas en la construcción inicial del `Criteria` | Aisladas en `baseFilters()`, separadas de los parámetros opcionales |
| Validación de campos | Al ejecutar SQL (columna/propiedad inexistente, tipo incompatible) | Al construir: `R2dbcCriteriaBuilder` resuelve el tipo Java vía `R2dbcMappingContext` y rechaza campos inexistentes con `FilterException`/`INVALID_FIELD` |
| Campos anidados (`a.b`) | Fallarían contra el mapping plano | Rechazo explícito y temprano: `FilterException` con código `INVALID_FIELD` ("Campo anidado no soportado en R2DBC") |
| Conversión de valores | Tal cual llega el parámetro | Conversión al tipo de la propiedad con `IValueConverter` (`DefaultValueConverter` por defecto) antes de armar el `Criteria` |
| Mismo vocabulario que JPA | No: allá `(root, query, cb) -> ...` | Sí: el mismo builder fluido (`equalTo`, `iLike`, `between`, `withWhen`) + `build()` en ambos |

### Qué no ganamos

- **Sin joins ni navegación:** R2DBC trabaja con campos planos (`categoriaId`). Un `"categoria.nombre"` como en JPA es rechazado con error tipado; habría que aplanar el campo (p. ej. con un alias de columna) antes de filtrar.
- La librería **no reemplaza** a `R2dbcEntityTemplate` ni al `Query.query(criteria)`: sigue haciendo falta ejecutar el `Criteria` que devuelve `build()`.
- **Sin paginación ni orden** en este ejemplo: `filters(...)` no recibe criterios de orden ni límites.
- La capa fluida de alto nivel (`equalTo`, `iLike`, `between`, `withWhen`, ...), el constructor con la clase de entidad y `policy(FilterPolicy)` requieren el core 2.4.0 (el que traen `r2dbc:2.4.0` y `spring:2.5.0`); con cores anteriores hay que construir `FilterCondition.where(campo)...` o `new FilterCondition(campo, FilterOperator.X, valor)` y pasar `FilterableFields.of(Producto.class)` por `withFilterable(FilterableFields)`.

## Seguridad: la allowlist y qué pasa si no se configura

`ProductoController` expone además `GET /api/v1/productos/generico?campo=…&valor=…` (vía `ProductoCriteria.byField`) para demostrar la allowlist:

- `campo=nombre` → `200`: `nombre` está anotado con `@Filterable`.
- `campo=sku` → **`400` con `code=INVALID_FIELD`**: `sku` existe en la entidad pero no está anotado; el `Criteria` ni se construye (ver `ProductoCriteriaSecurityTest`).

Si el código **no** pasara `Producto.class` al constructor `new R2dbcCriteriaBuilder(new FilterConditions(), Producto.class)` (ni una allowlist explícita), el builder aceptaría `sku` sin problema: por eso en este ejemplo la allowlist se configura siempre en `baseFilters()`. El test `sinConfigurarLaSeguridad…_advertencia` documenta ese riesgo.

## Arquitectura del proyecto

| Archivo | Rol |
| :--- | :--- |
| `controller/ProductoController.java` | `GET /api/v1/productos` → `Flux<Producto>` (WebFlux), `/generico` y mapeo `FilterException` → `400` |
| `service/ProductoService.java` | Delega en `ProductoCriteria` + `R2dbcEntityTemplate.select(...)` |
| `criteria/ProductoCriteria.java` | **El builder de filtros** (`baseFilters()` + `filters(...)` con `withWhen`) |
| `repository/IProductoRepository.java` | `R2dbcRepository<Producto, Long>` (declarado; el `findAll` filtrado usa el template) |
| `models/Producto.java` | Mapeo R2DBC plano: `categoriaId` → `@Column("categoria_id")`, sin relación navegable |

## Cómo correrlo

Este servicio **no crea el esquema ni siembra datos**: depende de que [`roony-jpa`](../roony-jpa/README.md) haya arrancado antes sobre la misma base (`roony_specification`).

```powershell
cd ..                       # raíz del laboratorio
docker compose up -d        # PostgreSQL 18 en localhost:5432

cd roony-jpa
.\mvnw spring-boot:run      # primero JPA: crea tablas y siembra (8080)

cd ..\roony-r2dbc
.\mvnw spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
```

Configuración (`application.properties`): URL R2DBC a `roony_specification` con usuario `roony`/`roony_dev`, `spring.sql.init.mode=never` (no ejecutar scripts de inicialización) y log SQL en `DEBUG`. El archivo **no define `server.port`**: sin el argumento `--server.port=8081` de arriba, escucha en el `8080` por defecto y colisiona con JPA si corren los dos.

## Probar

Con [`filtros-r2dbc.http`](../filtros-r2dbc.http) (VS Code REST Client, puerto 8081) o por terminal:

```powershell
curl "http://localhost:8081/api/v1/productos?nombre=notebook"
curl "http://localhost:8081/api/v1/productos?categoriaId=3&destacado=true"
curl "http://localhost:8081/api/v1/productos?precioMin=40000&precioMax=100000"

# Allowlist: 200 (campo permitido) y 400 INVALID_FIELD (campo no anotado, debe fallar)
curl "http://localhost:8081/api/v1/productos/generico?campo=nombre&valor=notebook"
curl "http://localhost:8081/api/v1/productos/generico?campo=sku&valor=COMP-001"
```

La respuesta siempre excluye los productos en `BORRADOR`, `AGOTADO` con `stock = 0` y `ARCHIVADO`, por la regla base de `baseFilters()` (los datos los siembra `roony-jpa`). Los `categoriaId` de ejemplo (1=Computación, 2=Periféricos, 3=Audio, 4=Hogar, 5=Deportes) dependen del orden de siembra en `DataSeeder`.
