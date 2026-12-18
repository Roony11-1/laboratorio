package io.github.roony11_1.roony_jpa.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import io.github.roony11_1.roony_jpa.models.Producto;

public interface IProductoRepository extends JpaRepository<Producto, Long>, JpaSpecificationExecutor<Producto>
{
    
}
