package io.github.roony11_1.roony_jpa.models;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import io.github.roony11_1.specification.core.filter.Filterable;

@Entity
@Table(name = "producto")
public class Producto
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sku", nullable = false, unique = true)
    private String sku;

    // Sin @Filterable: sku y descripcion NO son filtrables (la allowlist
    // los rechaza con INVALID_FIELD). Ver ProductoSpecification.
    @Filterable
    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

    @Filterable
    @Column(name = "precio", nullable = false)
    private int precio;

    @Filterable
    @Column(name = "stock", nullable = false)
    private int stock;

    @Filterable
    @Column(name = "destacado", nullable = false)
    private boolean destacado;

    @Filterable
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoProducto estado;

    @Filterable(nested = true)
    @ManyToOne
    @JsonBackReference
    private Categoria categoria;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getSku()
    {
        return sku;
    }

    public void setSku(String sku)
    {
        this.sku = sku;
    }

    public String getNombre()
    {
        return nombre;
    }

    public void setNombre(String nombre)
    {
        this.nombre = nombre;
    }

    public String getDescripcion()
    {
        return descripcion;
    }

    public void setDescripcion(String descripcion)
    {
        this.descripcion = descripcion;
    }

    public int getPrecio()
    {
        return precio;
    }

    public void setPrecio(int precio)
    {
        this.precio = precio;
    }

    public int getStock()
    {
        return stock;
    }

    public void setStock(int stock)
    {
        this.stock = stock;
    }

    public boolean isDestacado()
    {
        return destacado;
    }

    public void setDestacado(boolean destacado)
    {
        this.destacado = destacado;
    }

    public EstadoProducto getEstado()
    {
        return estado;
    }

    public void setEstado(EstadoProducto estado)
    {
        this.estado = estado;
    }

    public Categoria getCategoria()
    {
        return categoria;
    }

    public void setCategoria(Categoria categoria)
    {
        this.categoria = categoria;
    }
}