package io.github.roony11_1.roony_jpa.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.roony11_1.roony_jpa.models.Producto;
import io.github.roony11_1.roony_jpa.service.ProductoService;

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
    public ResponseEntity<List<Producto>> findWithFilter(
        @RequestParam(required = false) String nombre,
        @RequestParam(required = false) String categoria,
        @RequestParam(required = false) Integer precioMin,
        @RequestParam(required = false) Integer precioMax,
        @RequestParam(required = false) Boolean destacado)
    {
        return ResponseEntity.ok(
            productoService.findAll(nombre, categoria, precioMin, precioMax, destacado)
        );
    }
}