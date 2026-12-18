package io.github.roony11_1.roony_jpa.specification;

import java.util.List;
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
