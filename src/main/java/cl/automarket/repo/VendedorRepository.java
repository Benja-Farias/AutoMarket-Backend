package cl.automarket.repo;

import cl.automarket.model.Vendedor;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VendedorRepository extends MongoRepository<Vendedor, String> {
    boolean existsByCorreo(String correo);
}
