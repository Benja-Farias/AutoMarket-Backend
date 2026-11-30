package cl.automarket.repo;

import cl.automarket.model.Sucursal;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SucursalRepository extends MongoRepository<Sucursal, String> {
    boolean existsByIdSucursal(Integer idSucursal);
}
