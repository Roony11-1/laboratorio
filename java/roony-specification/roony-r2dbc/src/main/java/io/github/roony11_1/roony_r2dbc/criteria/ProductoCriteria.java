package io.github.roony11_1.roony_r2dbc.criteria;

import java.util.Objects;

import org.springframework.data.relational.core.query.Criteria;
import org.springframework.stereotype.Component;

import io.github.roony11_1.roony_r2dbc.models.EstadoProducto;
import io.github.roony11_1.roony_r2dbc.models.Producto;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.core.filter.FilterConditions;
import io.github.roony11_1.specification.core.filter.FilterableFields;
import io.github.roony11_1.specification.r2dbc.R2dbcCriteriaBuilder;

@Component
public class ProductoCriteria
{
    private R2dbcCriteriaBuilder baseFilters()
    {
        // Seguridad (allowlist): solo los campos con @Filterable en el
        // modelo son filtrables. Sin esto, el builder acepta cualquier
        // campo (ver el endpoint /generico y su ejemplo que falla).
        return new R2dbcCriteriaBuilder(new FilterConditions(), Producto.class)
            .withFilterable(FilterableFields.of(Producto.class))
            .withCondition(FilterCondition.where("estado").equalTo(EstadoProducto.PUBLICADO))
            .withCondition(FilterCondition.where("stock").greaterThan(0));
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
                value -> FilterCondition.where("nombre").iLike(value))
            .withWhen(
                categoriaId,
                Objects::nonNull,
                value -> FilterCondition.where("categoriaId").equalTo(value))
            .withWhen(
                precioMin != null && precioMax != null,
                () -> FilterCondition.where("precio").between(precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                () -> FilterCondition.where("precio").greaterThan(precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                () -> FilterCondition.where("precio").lessThan(precioMax))
            .withWhen(
                destacado,
                Objects::nonNull,
                value -> FilterCondition.where("destacado").equalTo(value));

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
            .withCondition(FilterCondition.where(field).equalTo(value))
            .build();
    }
}
