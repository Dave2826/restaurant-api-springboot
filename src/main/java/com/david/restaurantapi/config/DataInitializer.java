package com.david.restaurantapi.config;

import com.david.restaurantapi.entity.Mesa;
import com.david.restaurantapi.entity.Platillo;
import com.david.restaurantapi.entity.Usuario;
import com.david.restaurantapi.repository.MesaRepository;
import com.david.restaurantapi.repository.PlatilloRepository;
import com.david.restaurantapi.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Inicializa el catalogo base del restaurante al iniciar la aplicacion.
 *
 * <p>Siembra el menu base (15 platillos) y las 10 mesas cuando las tablas
 * estan vacias. El usuario administrador se crea unicamente si la variable
 * {@code APP_ADMIN_PASSWORD} esta definida; nunca se usa una contrasena por
 * defecto. Los datos de demos
 * fueron retirados: la base debe contener solo informacion real.
 *
 * <p>El metodo {@link #initializePlatillos()} es dual:
 * - Si la tabla platilloestá vacia (count == 0), siembra los 15 platillos
 *   iniciales con las imagenes por defecto correspondientes.
 * - Si ya existen platillos en la base de datos, actualiza el field
 *   imageUrl solo si está vacío o nulo, usando el nombre como identificador
 *   seguro (no afecta imagenes personalizadas ya asignadas). Esto permite
 *   corregir platillos precargados en instalaciones previas sin duplicarlos.
 *
 * @author David Morales Guerrero
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final MesaRepository mesaRepository;
    private final PlatilloRepository platilloRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;

    public DataInitializer(MesaRepository mesaRepository,
                           PlatilloRepository platilloRepository,
                           UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.seed.admin-password:}") String adminPassword) {
        this.mesaRepository = mesaRepository;
        this.platilloRepository = platilloRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        initializeUsers();
        initializeMesas();
        initializePlatillos();
    }

    private void initializeUsers() {
        // Se comprueba por nombre y no por conteo: si ya existen usuarios de
        // Firebase pero falta el admin, este puede aprovisionarse al reiniciar.
        if (usuarioRepository.findByUsername("admin").isPresent()) {
            return;
        }

        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("APP_ADMIN_PASSWORD no esta definida; no se crea el usuario admin. "
                    + "Definala y reinicie la aplicacion para aprovisionarlo.");
            return;
        }

        Usuario admin = new Usuario();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole("ADMIN");

        usuarioRepository.save(admin);
        log.info("Usuario admin aprovisionado desde APP_ADMIN_PASSWORD.");
    }

    private void initializeMesas() {
        if (mesaRepository.count() > 0) {
            return;
        }

        mesaRepository.saveAll(List.of(
            createMesa(1, 4, "Terraza"),
            createMesa(2, 2, "Interior"),
            createMesa(3, 6, "VIP"),
            createMesa(4, 6, "Terraza"),
            createMesa(5, 4, "Interior"),
            createMesa(6, 8, "Jardín"),
            createMesa(7, 2, "Terraza"),
            createMesa(8, 8, "Interior"),
            createMesa(9, 4, "VIP"),
            createMesa(10, 6, "Jardín")
        ));
    }

    private Mesa createMesa(int numeroMesa, int capacidad, String ubicacion) {
        Mesa mesa = new Mesa();
        mesa.setNumeroMesa(numeroMesa);
        mesa.setCapacidad(capacidad);
        mesa.setUbicacion(ubicacion);
        return mesa;
    }

    private void initializePlatillos() {
        // Caso 1: Tabla vacía — crear los 15 platillos iniciales con imágenes
        if (platilloRepository.count() == 0) {
            platilloRepository.saveAll(List.of(
                createPlatillo("Hamburguesa Clásica", "Carne de res con queso, lechuga y tomate.", "180.00", "Hamburguesas", true, "/images/default/hamburguesas/hamburguesa-clasica.jpg"),
                createPlatillo("Hamburguesa BBQ", "Carne premium con salsa BBQ, aros de cebolla y queso derretido.", "220.00", "Hamburguesas", true, "/images/default/hamburguesas/hamburguesa-doble.jpg"),
                createPlatillo("Hamburguesa Vegetariana", "Falafel, lechuga, tomate y aderezo de yogur.", "160.00", "Hamburguesas", true, "/images/default/hamburguesas/hamburguesa-pollo.jpg"),
                createPlatillo("Pizza Pepperoni", "Pizza con pepperoni y queso mozzarella.", "240.00", "Pizzas", true, "/images/default/pizzas/pizza-pepperoni.jpg"),
                createPlatillo("Pizza Margarita", "Pizza clásica con albahaca fresca, mozzarella y salsa de tomate.", "220.00", "Pizzas", true, "/images/default/pizzas/pizza-margarita.jpg"),
                createPlatillo("Pizza Hawaiana", "Pizza con jamón, piña y queso mozzarella.", "250.00", "Pizzas", true, "/images/default/pizzas/pizza-hawaiana.jpg"),
                createPlatillo("Tacos al Pastor", "Tres tacos al pastor con piña, cebolla y cilantro.", "120.00", "Tacos", true, "/images/default/tacos/tacos-al-pastor.jpg"),
                createPlatillo("Tacos de Carnitas", "Tres tacos de carnitas con cebolla, cilantro y salsa verde.", "130.00", "Tacos", true, "/images/default/tacos/tacos-asada.jpg"),
                createPlatillo("Tacos de Pollo", "Tres tacos de pollo con cebolla, cilantro y salsa roja.", "110.00", "Tacos", true, "/images/default/tacos/tacos-pollo.jpg"),
                createPlatillo("Ensalada César", "Lechuga romana, pollo, crutones, parmesano y aderezo César.", "150.00", "Ensaladas", true, "/images/default/ensaladas/ensalada-cesar.jpg"),
                createPlatillo("Ensalada Griega", "Lechuga, tomate, pepino, aceitunas, queso feta y vinagreta.", "140.00", "Ensaladas", true, "/images/default/ensaladas/ensalada-fresca.jpg"),
                createPlatillo("Refresco", "Bebida gaseosa de 600 ml.", "35.00", "Bebidas", true, "/images/default/bebidas/refresco.jpg"),
                createPlatillo("Agua Natural", "Agua purificada de 600 ml.", "20.00", "Bebidas", true, "/images/default/bebidas/limonada.jpg"),
                createPlatillo("Pastel de Chocolate", "Rebanada de pastel de chocolate con cobertura.", "90.00", "Postres", true, "/images/default/postres/pastel-chocolate.jpg"),
                createPlatillo("Flan Napolitano", "Flan cremoso con caramelo.", "75.00", "Postres", true, "/images/default/postres/sundae.jpg")
            ));
            return;
        }

        // Caso 2: Ya existen platillos — actualizar imageUrl solo si está vacío o nulo,
        // usando el nombre como identificador seguro (no afecta imágenes personalizadas)
        Iterator<Platillo> iterator = platilloRepository.findAll().iterator();
        while (iterator.hasNext()) {
            Platillo p = iterator.next();
            // Solo actualizamos imageUrl si está vacío o es null; dejamos intactas las imágenes personalizadas
            if (p.getImageUrl() == null || p.getImageUrl().isBlank()) {
                String url = switch (p.getNombre()) {
                    case "Hamburguesa Clásica" -> "/images/default/hamburguesas/hamburguesa-clasica.jpg";
                    case "Hamburguesa BBQ" -> "/images/default/hamburguesas/hamburguesa-doble.jpg";
                    case "Hamburguesa Vegetariana" -> "/images/default/hamburguesas/hamburguesa-pollo.jpg";
                    case "Pizza Pepperoni" -> "/images/default/pizzas/pizza-pepperoni.jpg";
                    case "Pizza Margarita" -> "/images/default/pizzas/pizza-margarita.jpg";
                    case "Pizza Hawaiana" -> "/images/default/pizzas/pizza-hawaiana.jpg";
                    case "Tacos al Pastor" -> "/images/default/tacos/tacos-al-pastor.jpg";
                    case "Tacos de Carnitas" -> "/images/default/tacos/tacos-asada.jpg";
                    case "Tacos de Pollo" -> "/images/default/tacos/tacos-pollo.jpg";
                    case "Ensalada César" -> "/images/default/ensaladas/ensalada-cesar.jpg";
                    case "Ensalada Griega" -> "/images/default/ensaladas/ensalada-fresca.jpg";
                    case "Refresco" -> "/images/default/bebidas/refresco.jpg";
                    case "Agua Natural" -> "/images/default/bebidas/limonada.jpg";
                    case "Pastel de Chocolate" -> "/images/default/postres/pastel-chocolate.jpg";
                    case "Flan Napolitano" -> "/images/default/postres/sundae.jpg";
                    default -> null;
                };
                if (url != null) {
                    p.setImageUrl(url);
                    platilloRepository.save(p);
                }
            }
        }
    }

    private Platillo createPlatillo(String nombre, String descripcion, String precio, String categoria, boolean disponible, String imageUrl) {
        Platillo platillo = new Platillo();
        platillo.setNombre(nombre);
        platillo.setDescripcion(descripcion);
        platillo.setPrecio(new BigDecimal(precio));
        platillo.setCategoria(categoria);
        platillo.setDisponible(disponible);
        platillo.setImageUrl(imageUrl);
        return platillo;
    }
}