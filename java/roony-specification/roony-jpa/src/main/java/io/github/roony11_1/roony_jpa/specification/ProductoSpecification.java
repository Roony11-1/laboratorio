package io.github.roony11_1.roony_jpa.specification;

import java.util.Objects;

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
        // Seguridad (allowlist): solo los campos con @Filterable en el
        // modelo son filtrables. Sin esto, el builder acepta cualquier
        // campo (ver el endpoint /generico y su ejemplo que falla).
        return specifications.<Producto>create()
            .withFilterable(Producto.class)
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
            .withWhen(
                nombre,
                s -> !s.isBlank(),
                (b, value) -> b.iLike("nombre", value))
            .withWhen(
                categoria,
                s -> !s.isBlank(),
                (b, value) -> b.equalTo("categoria.nombre", value))
            .withWhen(
                precioMin != null && precioMax != null,
                b -> b.between("precio", precioMin, precioMax))
            .withWhen(
                precioMin != null && precioMax == null,
                b -> b.greaterThanOrEqualTo("precio", precioMin))
            .withWhen(
                precioMax != null && precioMin == null,
                b -> b.lessThanOrEqualTo("precio", precioMax))
            .withWhen(
                destacado,
                Objects::nonNull,
                (b, value) -> b.equalTo("destacado", value));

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
