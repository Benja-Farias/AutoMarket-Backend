package cl.automarket.service;

import cl.automarket.api.Dtos;
import cl.automarket.model.Vehicle;
import cl.automarket.repo.VehicleRepository;
import cl.automarket.repo.SucursalRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class VehicleService {
    private final VehicleRepository repository;
    private final MongoTemplate mongoTemplate;
    private final SucursalRepository sucursales;

    public VehicleService(VehicleRepository repository, MongoTemplate mongoTemplate, SucursalRepository sucursales) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
        this.sucursales = sucursales;
    }

    // Público: catálogo de vehículos
    public List<Dtos.VehicleView> all() {
        return repository.findAll().stream()
                .map(Dtos.VehicleView::from)
                .toList();
    }

    public Dtos.VehicleView one(String id) {
        return Dtos.VehicleView.from(find(id));
    }

    public ResponseEntity<Dtos.VehicleView> create(Dtos.VehicleInput input) {
        Vehicle vehicle = new Vehicle();
        fill(vehicle, input);
        verifyVin(vehicle.vin, null);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Dtos.VehicleView.from(repository.save(vehicle)));
    }

    public Dtos.VehicleView update(
            String id,
            Dtos.VehicleInput input
    ) {
        Vehicle vehicle = find(id);
        fill(vehicle, input);
        verifyVin(vehicle.vin, vehicle.id);

        return Dtos.VehicleView.from(repository.save(vehicle));
    }

    public ResponseEntity<Void> delete(String id) {
        Vehicle vehicle = find(id);

        if (vehicle.vin != null && !vehicle.vin.isBlank()) {
            Query reference = Query.query(Criteria.where("vin").is(vehicle.vin));

            if (isReferenced("ventas", reference) || isReferenced("reservas", reference)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No se puede eliminar un vehículo asociado a ventas o reservas"
                );
            }
        }

        for (String collection : List.of("ventas", "reservas")) {
            if (isReferenced(collection, Query.query(Criteria.where("vehiculoId").is(vehicle.id)))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Vehículo asociado a ventas o reservas");
            }
        }
        repository.delete(vehicle);
        return ResponseEntity.noContent().build();
    }

    private boolean isReferenced(String collection, Query query) {
        return mongoTemplate.collectionExists(collection)
                && mongoTemplate.exists(query, collection);
    }

    private Vehicle find(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Vehículo no encontrado")
        );
    }

    private void verifyVin(String vin, String currentId) {
        if (vin == null || vin.isBlank()) {
            return;
        }

        repository.findByVin(vin).ifPresent(existing -> {
            if (!Objects.equals(existing.id, currentId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "VIN duplicado");
            }
        });
    }

    private void fill(Vehicle vehicle, Dtos.VehicleInput input) {
        if (!Set.of("Nuevo", "Usado").contains(input.estado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Condición inválida");
        }

        vehicle.marca = input.marca().trim();
        vehicle.modelo = input.modelo().trim();
        vehicle.anio = input.anio();
        vehicle.transmision = input.transmision().trim();
        vehicle.km = input.km();
        vehicle.combustible = input.combustible().trim();
        vehicle.precio = input.precio();
        vehicle.estado = input.estado();
        vehicle.imagen = input.imagen() == null ? "auto1" : input.imagen();
        if (input.imagenes() != null) {
            if (input.imagenes().size() > 5 || input.imagenes().stream().anyMatch(x -> x == null || !x.matches("/api/v1/imagenes/[0-9a-f-]{36}\\.(jpg|png|webp)"))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Referencias de imágenes inválidas");
            }
            vehicle.imagenes = List.copyOf(input.imagenes());
        }
        vehicle.destacado = Boolean.TRUE.equals(input.destacado());

        vehicle.vin = input.vin() == null || input.vin().isBlank()
                ? null : input.vin().trim();
        vehicle.color = input.color() == null ? null : input.color().trim();
        vehicle.tipoVehiculo = input.tipoVehiculo() == null
                ? null : input.tipoVehiculo().trim();
        if (input.idSucursal() != null && !sucursales.existsByIdSucursal(input.idSucursal())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sucursal seleccionada no existe");
        }
        vehicle.idSucursal = input.idSucursal();
        vehicle.estadoInventario = input.estadoInventario() == null
                ? "DISPONIBLE" : input.estadoInventario();
    }
}
