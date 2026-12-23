package io.github.roony11_1.roony_jpa.models;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.*;

import io.github.roony11_1.specification.core.filter.Filterable;

@Entity
@Table(name = "categoria")
public class Categoria
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Filterable
    @Column(name = "nombre", nullable = false, unique = true)
    private String nombre;

    @Column(name = "activa", nullable = false)
    private boolean activa;

    @OneToMany(mappedBy = "categoria")
    @JsonManagedReference
    private List<Producto> productos;

    public Long getId()
    {
        return id;
    }

    public String getNombre()
    {
        return nombre;
    }

    public boolean isActiva()
    {
        return activa;
    }

    public List<Producto> getProductos()
    {
        return productos;
    }

    public void setNombre(String nombre)
    {
        this.nombre = nombre;
    }

    public void setActiva(boolean activa)
    {
        this.activa = activa;
    }
}