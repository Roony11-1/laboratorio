package io.github.roony11_1.roony_r2dbc.criteria;

import org.junit.jupiter.api.Test;

import io.github.roony11_1.specification.core.exceptions.FilterErrorCode;
import io.github.roony11_1.specification.core.exceptions.FilterException;
import io.github.roony11_1.specification.core.filter.FilterCondition;
import io.github.roony11_1.specification.r2dbc.R2dbcCriteriaBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Demuestra la allowlist (@Filterable) en el ejemplo R2DBC:
 * cuando la clase de entidad se pasa al constructor del builder, un campo
 * no declarado es rechazado al construir el Criteria; si no se pasa la
 * clase ni una allowlist explícita, el builder acepta cualquier campo
 * (por eso el ejemplo usa new R2dbcCriteriaBuilder(..., Producto.class)).
 */
class ProductoCriteriaSecurityTest
{
    private final ProductoCriteria criteria = new ProductoCriteria();

    @Test
    void filtroNormalConCamposPermitidosConstruye()
    {
        assertThatCode(() -> criteria.filters("notebook", 3L, 1, 10, true))
            .doesNotThrowAnyException();
        assertThat(criteria.filters(null, null, null, null, null).isEmpty()).isFalse();
    }

    @Test
    void campoNoFiltrableFallaConInvalidField()
    {
        // sku y descripcion existen en la entidad pero NO tienen @Filterable
        assertThatThrownBy(() -> criteria.byField("sku", "COMP-001"))
            .isInstanceOfSatisfying(FilterException.class, ex ->
                assertThat(ex.getCode()).isEqualTo(FilterErrorCode.INVALID_FIELD));
        assertThatThrownBy(() -> criteria.byField("descripcion", "x"))
            .isInstanceOfSatisfying(FilterException.class, ex ->
                assertThat(ex.getCode()).isEqualTo(FilterErrorCode.INVALID_FIELD));
    }

    @Test
    void campoPermitidoEnEndpointGenericoConstruye()
    {
        assertThatCode(() -> criteria.byField("nombre", "notebook"))
            .doesNotThrowAnyException();
    }

    @Test
    void sinConfigurarLaSeguridadElBuilderAceptaCualquierCampo_advertencia()
    {
        // Esto es exactamente el riesgo: si no se pasa la clase de entidad
        // al constructor ni withFilterable(...), no hay allowlist y la
        // condicion sobre 'sku' se construye sin problema.
        // El ejemplo NO hace esto: ProductoCriteria siempre pasa Producto.class.
        var criteriaSinSeguridad = new R2dbcCriteriaBuilder()
            .withCondition(FilterCondition.where("sku").equalTo("COMP-001"))
            .build();

        assertThat(criteriaSinSeguridad.isEmpty()).isFalse();
    }
}
