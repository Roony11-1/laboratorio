package io.github.roony11_1.roony_r2dbc.repository;

import org.springframework.data.r2dbc.repository.R2dbcRepository;

import io.github.roony11_1.roony_r2dbc.models.Producto;
import reactor.core.publisher.Flux;

public interface IProductoRepository extends R2dbcRepository<Producto, Long>
{
    Flux<Producto> findByCategoriaId(Long categoriaId);
}
