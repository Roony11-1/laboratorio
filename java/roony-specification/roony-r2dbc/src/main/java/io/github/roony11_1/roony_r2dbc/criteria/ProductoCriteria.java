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