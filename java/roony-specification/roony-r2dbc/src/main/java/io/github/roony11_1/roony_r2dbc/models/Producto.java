package io.github.roony11_1.roony_r2dbc.models;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import io.github.roony11_1.specification.core.filter.Filterable;

@Table("producto")
public class Producto
{
    @Id
    private Long id;

    @Column("sku")
    private String sku;

    // Sin @Filterable: sku y descripcion NO son filtrables (la allowlist
    // los rechaza con INVALID_FIELD). Ver ProductoCriteria.
    @Filterable
    @Column("nombre")
    private String nombre;

    @Column("descripcion")
    private String descripcion;

    @Filterable
    @Column("precio")
    private int precio;

    @Filterable
    @Column("stock")
    private int stock;

    @Filterable
    @Column("destacado")
    private boolean destacado;

    @Filterable
    @Column("estado")
    private EstadoProducto estado;

    @Filterable
    @Column("categoria_id")
    private Long categoriaId;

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

    public Long getCategoriaId()
    {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId)
    {
        this.categoriaId = categoriaId;
    }
}