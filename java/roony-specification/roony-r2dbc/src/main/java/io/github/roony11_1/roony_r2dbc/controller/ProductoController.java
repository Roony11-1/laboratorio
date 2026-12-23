package io.github.roony11_1.roony_r2dbc.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.github.roony11_1.roony_r2dbc.models.Producto;
import io.github.roony11_1.roony_r2dbc.service.ProductoService;
import io.github.roony11_1.specification.core.exceptions.FilterException;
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

    /**
     * Demostracion de la allowlist: campo permitido -> 200;
     * campo no anotado con @Filterable (sku, descripcion) -> 400
     * INVALID_FIELD sin tocar la base de datos.
     */
    @GetMapping("/generico")
    public Flux<Producto> findByField(
        @RequestParam String campo,
        @RequestParam(required = false) String valor)
    {
        return productoService.findByField(campo, valor);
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