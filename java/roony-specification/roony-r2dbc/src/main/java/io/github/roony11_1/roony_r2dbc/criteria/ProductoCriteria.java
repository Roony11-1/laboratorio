package io.github.roony11_1.roony_r2dbc.criteria;

import java.util.Objects;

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
        // Seguridad (allowlist): solo los campos con @Filterable en el
        // modelo son filtrables. Sin esto, el builder acepta cualquier
        // campo (ver el endpoint /generico y su ejemplo que falla).
        return new R2dbcCriteriaBuilder(new FilterConditions(), Producto.class)
            .withFilterable(Producto.class)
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
            .withWhen(
                nombre,
                s -> !s.isBlank(),
                (b, value) -> b.iLike("nombre", value))
            .withWhen(
                categoriaId,
                Objects::nonNull,
                (b, value) -> b.equalTo("categoriaId", value))
            .withWhen(
                precioMin != null && precioMax != null,
                b -> b.between("precio", precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                b -> b.greaterThan("precio", precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                b -> b.lessThan("precio", precioMax))
            .withWhen(
                destacado,
                Objects::nonNull,
                (b, value) -> b.equalTo("destacado", value));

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
