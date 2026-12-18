package io.github.roony11_1;

import io.github.roony11_1.service.PropiedadService;

public class Main 
{
    public static void main(String[] args) 
    {
        var service = new PropiedadService();

        var future = service.buscarAsync();

        System.out.println("Esperando");

        var propiedades = future.join();

        propiedades.forEach(System.out::println);
    }
}