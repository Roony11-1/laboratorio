package io.github.roony11_1.roony_jpa.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.github.roony11_1.roony_jpa.models.Categoria;
import io.github.roony11_1.roony_jpa.models.EstadoProducto;
import io.github.roony11_1.roony_jpa.models.Producto;
import io.github.roony11_1.roony_jpa.repository.ICategoriaRepository;
import io.github.roony11_1.roony_jpa.repository.IProductoRepository;

@Configuration
public class DataSeeder
{
    @Bean
    CommandLineRunner seedDatabase(
        ICategoriaRepository categoriaRepository,
        IProductoRepository productoRepository)
    {
        return args ->
        {
            if (categoriaRepository.count() > 0)
                return;

            List<Categoria> categorias = categoriaRepository.saveAll(List.of(
                crearCategoria("Computación", true),
                crearCategoria("Periféricos", true),
                crearCategoria("Audio", true),
                crearCategoria("Hogar", true),
                crearCategoria("Deportes", false)
            ));

            productoRepository.saveAll(List.of(
                crearProducto("COMP-001", "Notebook Lenovo IdeaPad", "Notebook para trabajo y estudio", 549990, 12, true, EstadoProducto.PUBLICADO, categorias.get(0)),
                crearProducto("COMP-002", "Notebook ASUS TUF", "Notebook orientado a gaming", 899990, 5, true, EstadoProducto.PUBLICADO, categorias.get(0)),
                crearProducto("COMP-003", "Monitor Samsung 24 pulgadas", "Monitor Full HD", 129990, 20, false, EstadoProducto.PUBLICADO, categorias.get(0)),
                crearProducto("COMP-004", "Mini PC Intel NUC", "Equipo compacto", 299990, 0, false, EstadoProducto.AGOTADO, categorias.get(0)),
                crearProducto("COMP-005", "Notebook HP Pavilion", "Notebook en preparación", 479990, 8, false, EstadoProducto.BORRADOR, categorias.get(0)),

                crearProducto("PERI-001", "Teclado mecánico Redragon", "Teclado mecánico RGB", 39990, 30, true, EstadoProducto.PUBLICADO, categorias.get(1)),
                crearProducto("PERI-002", "Mouse Logitech G502", "Mouse gaming", 49990, 15, false, EstadoProducto.PUBLICADO, categorias.get(1)),
                crearProducto("PERI-003", "Mousepad XL", "Mousepad de escritorio", 12990, 0, false, EstadoProducto.AGOTADO, categorias.get(1)),
                crearProducto("PERI-004", "Webcam Logitech C920", "Cámara Full HD", 69990, 7, true, EstadoProducto.PUBLICADO, categorias.get(1)),

                crearProducto("AUD-001", "Audífonos Sony WH-CH720N", "Audífonos inalámbricos", 89990, 10, true, EstadoProducto.PUBLICADO, categorias.get(2)),
                crearProducto("AUD-002", "Parlante JBL Go 4", "Parlante Bluetooth portátil", 49990, 25, false, EstadoProducto.PUBLICADO, categorias.get(2)),
                crearProducto("AUD-003", "Micrófono HyperX SoloCast", "Micrófono USB", 59990, 0, true, EstadoProducto.AGOTADO, categorias.get(2)),
                crearProducto("AUD-004", "Audífonos antiguos", "Producto descontinuado", 19990, 0, false, EstadoProducto.ARCHIVADO, categorias.get(2)),

                crearProducto("HOG-001", "Aspiradora Xiaomi", "Aspiradora inalámbrica", 159990, 4, true, EstadoProducto.PUBLICADO, categorias.get(3)),
                crearProducto("HOG-002", "Lámpara LED escritorio", "Lámpara regulable", 24990, 18, false, EstadoProducto.PUBLICADO, categorias.get(3)),
                crearProducto("HOG-003", "Hervidor eléctrico", "Hervidor de acero inoxidable", 19990, 0, false, EstadoProducto.AGOTADO, categorias.get(3)),

                crearProducto("DEP-001", "Botella deportiva", "Botella reutilizable", 9990, 50, false, EstadoProducto.PUBLICADO, categorias.get(4)),
                crearProducto("DEP-002", "Mancuernas ajustables", "Set de entrenamiento", 79990, 6, true, EstadoProducto.PUBLICADO, categorias.get(4))
            ));
        };
    }

    private static Categoria crearCategoria(String nombre, boolean activa)
    {
        Categoria categoria = new Categoria();
        categoria.setNombre(nombre);
        categoria.setActiva(activa);
        return categoria;
    }

    private static Producto crearProducto(
        String sku,
        String nombre,
        String descripcion,
        int precio,
        int stock,
        boolean destacado,
        EstadoProducto estado,
        Categoria categoria)
    {
        Producto producto = new Producto();
        producto.setSku(sku);
        producto.setNombre(nombre);
        producto.setDescripcion(descripcion);
        producto.setPrecio(precio);
        producto.setStock(stock);
        producto.setDestacado(destacado);
        producto.setEstado(estado);
        producto.setCategoria(categoria);

        return producto;
    }
}