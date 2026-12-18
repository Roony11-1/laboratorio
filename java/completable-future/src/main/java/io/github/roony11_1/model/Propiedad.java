package io.github.roony11_1.model;

public class Propiedad 
{
    private final String direccion;
    private final double precio;

    public Propiedad(String direccion, double precio)
    {
        this.direccion = direccion;
        this.precio = precio;
    }

    public String getDireccion()
    {
        return direccion;
    }

    public double getPrecio()
    {
        return precio;
    }
}
