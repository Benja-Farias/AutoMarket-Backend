package cl.automarket.repo;

import cl.automarket.model.Vehicle;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface VehicleRepository extends MongoRepository<Vehicle, String> {
    Optional<Vehicle> findByVin(String vin);
    long countByIdSucursal(Integer idSucursal);
    long countByIdSucursalAndEstadoInventario(Integer idSucursal, String estadoInventario);
}
