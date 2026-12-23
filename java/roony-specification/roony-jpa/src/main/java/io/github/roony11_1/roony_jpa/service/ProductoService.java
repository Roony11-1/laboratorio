package io.github.roony11_1.roony_jpa.service;

import java.util.List;

import org.springframework.stereotype.Service;

import io.github.roony11_1.roony_jpa.models.Producto;
import io.github.roony11_1.roony_jpa.repository.IProductoRepository;
import io.github.roony11_1.roony_jpa.specification.ProductoSpecification;

@Service
public class ProductoService 
{
    private final IProductoRepository productoRepository;
    private final ProductoSpecification productoSpecification;

    public ProductoService(IProductoRepository productoRepository, ProductoSpecification productoSpecification)
    {
        this.productoRepository = productoRepository;
        this.productoSpecification = productoSpecification;
    }

    /**
     * Metodo que devuelve productos con filtros opcionales de nombre (ILike), Categoría (Equals), precio (Between, Greater, Less) y destacado (Equals)
     * siempre filtra por estado = publicado, stock > 0
     */
    public List<Producto> findAll(String nombre, String categoria, Integer precioMin, Integer precioMax, Boolean destacado)
    {
        return productoRepository.findAll(productoSpecification.filters(nombre, categoria, precioMin, precioMax, destacado));
    }

    /**
     * Filtro generico campo=valor SOLO para demostrar la allowlist:
     * si el campo no esta anotado con @Filterable, la Specification ni
     * siquiera se construye (FilterException INVALID_FIELD -> 400).
     */
    public List<Producto> findByField(String campo, Object valor)
    {
        return productoRepository.findAll(productoSpecification.byField(campo, valor));
    }
}
