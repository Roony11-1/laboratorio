package io.github.roony11_1.roony_jpa.specification;

import java.util.Objects;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import io.github.roony11_1.roony_jpa.models.EstadoProducto;
import io.github.roony11_1.roony_jpa.models.Producto;
import io.github.roony11_1.specification.core.filter.FilterCondition;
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

        // Seguridad (allowlist): solo los campos con @Filterable en el
        // modelo son filtrables. Sin esto, el builder acepta cualquier
        // campo (ver el endpoint /generico y su ejemplo que falla).
        specification
            .withFilterable(Producto.class)
            .withCondition(FilterCondition.where("estado").equalTo(EstadoProducto.PUBLICADO))
            .withCondition(FilterCondition.where("stock").greaterThan(0));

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
                value -> FilterCondition.where("nombre").iLike(value))
            .withWhen(
                categoria,
                s -> !s.isBlank(),
                value -> FilterCondition.where("categoria.nombre").equalTo(value))
            .withWhen(
                precioMin != null && precioMax != null,
                () -> FilterCondition.where("precio").between(precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                () -> FilterCondition.where("precio").greaterThanOrEqualTo(precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                () -> FilterCondition.where("precio").lessThanOrEqualTo(precioMax))
            .withWhen(
                destacado,
                Objects::nonNull,
                value -> FilterCondition.where("destacado").equalTo(value));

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
        var specification = baseFilters();

        specification.withCondition(FilterCondition.where(field).equalTo(value));

        return specification.build();
    }
}
