package io.github.roony11_1.roony_jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.roony11_1.roony_jpa.models.Categoria;

public interface ICategoriaRepository extends JpaRepository<Categoria, Long>
{
    
}
