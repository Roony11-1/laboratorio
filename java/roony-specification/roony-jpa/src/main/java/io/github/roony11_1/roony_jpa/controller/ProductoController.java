package io.github.roony11_1.roony_jpa.controller;

import java.util.List;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.roony11_1.roony_jpa.models.Producto;
import io.github.roony11_1.roony_jpa.service.ProductoService;
import io.github.roony11_1.specification.core.exceptions.FilterException;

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

    /**
     * Demostracion de la allowlist: campo permitido -> 200;
     * campo no anotado con @Filterable (sku, descripcion) -> 400
     * INVALID_FIELD sin tocar la base de datos.
     */
    @GetMapping("/generico")
    public ResponseEntity<List<Producto>> findByField(
        @RequestParam String campo,
        @RequestParam(required = false) String valor)
    {
        return ResponseEntity.ok(productoService.findByField(campo, valor));
    }

    @ExceptionHandler(FilterException.class)
    public ResponseEntity<Map<String, String>> handleFilterException(FilterException ex)
    {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
            "code", String.valueOf(ex.getCode()),
            "field", String.valueOf(ex.getField()),
            "message", ex.getDetail()));
    }
}