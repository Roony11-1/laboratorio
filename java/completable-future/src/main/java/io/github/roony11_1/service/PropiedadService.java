package io.github.roony11_1.service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import io.github.roony11_1.model.Propiedad;

public class PropiedadService 
{
    public List<Propiedad> buscar() throws InterruptedException
    {
        var propiedades = List.of(
            new Propiedad("Alameda", 100), 
            new Propiedad("Apoquindo", 300));

        Thread.sleep(2000);

        return propiedades;
    }

    public CompletableFuture<List<Propiedad>> buscarAsync()
    {
        return CompletableFuture.supplyAsync(() ->
        {
            try 
            {
                return buscar();
            } 
            catch (InterruptedException e) 
            {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        });
    }
}
