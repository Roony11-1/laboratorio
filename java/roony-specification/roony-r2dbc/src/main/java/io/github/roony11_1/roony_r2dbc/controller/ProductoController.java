package io.github.roony11_1.roony_r2dbc.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.roony11_1.roony_r2dbc.models.Producto;
import io.github.roony11_1.roony_r2dbc.service.ProductoService;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/productos")
public class ProductoController
{
    private final ProductoService productoService;

    public ProductoController(ProductoService productoService)
    {
        this.productoService = productoService;
    }

    @GetMapping
    public Flux<Producto> findWithFilter(
        @RequestParam(required = false) String nombre,
        @RequestParam(required = false) Long categoriaId,
        @RequestParam(required = false) Integer precioMin,
        @RequestParam(required = false) Integer precioMax,
        @RequestParam(required = false) Boolean destacado)
    {
        return productoService.findAll(nombre, categoriaId, precioMin, precioMax, destacado);
    }
}