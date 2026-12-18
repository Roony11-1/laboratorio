package io.github.roony11_1.roony_r2dbc.repository;

import org.springframework.data.r2dbc.repository.R2dbcRepository;

import io.github.roony11_1.roony_r2dbc.models.Categoria;
import reactor.core.publisher.Flux;

public interface ICategoriaRepository extends R2dbcRepository<Categoria, Long>
{
    Flux<Categoria> findByActivaTrue();
}