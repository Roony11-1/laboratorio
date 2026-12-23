package io.github.roony11_1.roony_r2dbc.service;

import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import org.springframework.stereotype.Service;

import io.github.roony11_1.roony_r2dbc.models.Producto;
import io.github.roony11_1.roony_r2dbc.repository.IProductoRepository;
import io.github.roony11_1.roony_r2dbc.criteria.ProductoCriteria;
import reactor.core.publisher.Flux;

@Service
public class ProductoService
{
    private final R2dbcEntityTemplate template;
    private final ProductoCriteria productoCriteria;

    public ProductoService(
        R2dbcEntityTemplate template,
        ProductoCriteria productoCriteria)
    {
        this.template = template;
        this.productoCriteria = productoCriteria;
    }

    public Flux<Producto> findAll(
        String nombre,
        Long categoriaId,
        Integer precioMin,
        Integer precioMax,
        Boolean destacado)
    {
        Criteria criteria = productoCriteria.filters(nombre, categoriaId, precioMin, precioMax, destacado);
        return template.select(Query.query(criteria), Producto.class);
    }

    /**
     * Filtro generico campo=valor SOLO para demostrar la allowlist:
     * si el campo no esta anotado con @Filterable, el Criteria ni
     * siquiera se construye (FilterException INVALID_FIELD -> 400).
     */
    public Flux<Producto> findByField(String campo, Object valor)
    {
        Criteria criteria = productoCriteria.byField(campo, valor);
        return template.select(Query.query(criteria), Producto.class);
    }
}