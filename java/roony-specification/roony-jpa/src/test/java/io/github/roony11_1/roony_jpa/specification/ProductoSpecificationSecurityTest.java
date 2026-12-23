package io.github.roony11_1.roony_jpa.specification;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import io.github.roony11_1.roony_jpa.models.Producto;
import io.github.roony11_1.specification.core.exceptions.FilterErrorCode;
import io.github.roony11_1.specification.core.exceptions.FilterException;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.spring.FilterSpecificationBuilder;
import io.github.roony11_1.specification.spring.FilterSpecificationBuilderFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Demuestra la allowlist (@Filterable) en el ejemplo JPA:
 * cuando la clase de entidad se pasa al builder (create(Producto.class)),
 * un campo no declarado es rechazado al construir la Specification; si no
 * se pasa la clase ni una allowlist explícita, el builder acepta cualquier
 * campo (por eso el ejemplo siempre llama a create(Producto.class)).
 */
class ProductoSpecificationSecurityTest
{
    private final ProductoSpecification specification =
        new ProductoSpecification(new FilterSpecificationBuilderFactory());

    @Test
    void filtroNormalConCamposPermitidosConstruye()
    {
        assertThatCode(() -> specification.filters("notebook", "Audio", 1, 10, true))
            .doesNotThrowAnyException();
    }

    @Test
    void campoNoFiltrableFallaConInvalidField()
    {
        // sku y descripcion existen en la entidad pero NO tienen @Filterable
        assertThatThrownBy(() -> specification.byField("sku", "COMP-001"))
            .isInstanceOfSatisfying(FilterException.class, ex ->
                assertThat(ex.getCode()).isEqualTo(FilterErrorCode.INVALID_FIELD));
        assertThatThrownBy(() -> specification.byField("descripcion", "x"))
            .isInstanceOfSatisfying(FilterException.class, ex ->
                assertThat(ex.getCode()).isEqualTo(FilterErrorCode.INVALID_FIELD));
    }

    @Test
    void campoPermitidoEnEndpointGenericoConstruye()
    {
        assertThatCode(() -> specification.byField("nombre", "notebook"))
            .doesNotThrowAnyException();
    }

    @Test
    void sinConfigurarLaSeguridadElBuilderAceptaCualquierCampo_advertencia()
    {
        // Esto es exactamente el riesgo: si no se pasa la clase de entidad
        // (create() sin Class) ni withFilterable(...), no hay allowlist y la
        // condicion sobre 'sku' se construye sin problema.
        // El ejemplo NO hace esto: ProductoSpecification usa create(Producto.class).
        FilterSpecificationBuilder<Producto> builder = new FilterSpecificationBuilderFactory().create();

        Specification<Producto> spec = builder
            .withCondition(FilterCondition.where("sku").equalTo("COMP-001"))
            .build();

        assertThat(spec).isNotNull();
    }
}
