package cl.automarket.api;

import cl.automarket.model.Sucursal;
import cl.automarket.repo.SucursalRepository;
import cl.automarket.repo.VehicleRepository;
import cl.automarket.repo.VendedorRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping({"/api/admin/sucursales", "/api/v1/admin/sucursales"})
@SecurityRequirement(name = "bearerAuth")
public class SucursalController {
    private final SucursalRepository sucursales;
    private final VehicleRepository vehiculos;
    private final VendedorRepository vendedores;

    public SucursalController(SucursalRepository sucursales, VehicleRepository vehiculos,
                              VendedorRepository vendedores) {
        this.sucursales = sucursales;
        this.vehiculos = vehiculos;
        this.vendedores = vendedores;
    }

    public record Input(@NotNull @Min(1) Integer idSucursal,
                        @NotBlank @Size(max=100) String nombre,
                        @NotBlank @Size(max=200) String direccion,
                        @NotBlank @Size(max=100) String ciudad,
                        @Size(max=30) String telefono) {}

    public record View(String id, Integer idSucursal, String nombre, String direccion,
                       String ciudad, String telefono, long cantidadVehiculos, long disponibles) {}

    private View view(Sucursal s) {
        return new View(s.id, s.idSucursal, s.nombre, s.direccion, s.ciudad, s.telefono,
                vehiculos.countByIdSucursal(s.idSucursal),
                vehiculos.countByIdSucursalAndEstadoInventario(s.idSucursal, "DISPONIBLE"));
    }

    @GetMapping
    public List<View> all() { return sucursales.findAll().stream().map(this::view).toList(); }

    @GetMapping("/{id}")
    public View one(@PathVariable String id) { return view(find(id)); }

    @PostMapping
    public ResponseEntity<View> create(@Valid @RequestBody Input input) {
        if (sucursales.existsByIdSucursal(input.idSucursal())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ID de sucursal ya registrado");
        }
        Sucursal s = new Sucursal();
        fill(s, input);
        return ResponseEntity.status(HttpStatus.CREATED).body(view(sucursales.save(s)));
    }

    @PutMapping("/{id}")
    public View update(@PathVariable String id, @Valid @RequestBody Input input) {
        Sucursal s = find(id);
        if (!Objects.equals(s.idSucursal, input.idSucursal())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El ID de sucursal no puede cambiar porque relaciona vehículos y vendedores");
        }
        fill(s, input);
        return view(sucursales.save(s));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        Sucursal s = find(id);
        if (vehiculos.countByIdSucursal(s.idSucursal) > 0 ||
                vendedores.findAll().stream().anyMatch(v -> Objects.equals(v.idSucursal, s.idSucursal))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar una sucursal con vehículos o vendedores asociados");
        }
        sucursales.delete(s);
        return ResponseEntity.noContent().build();
    }

    private Sucursal find(String id) {
        return sucursales.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Sucursal no encontrada"));
    }

    private void fill(Sucursal s, Input d) {
        s.idSucursal = d.idSucursal();
        s.nombre = d.nombre().trim();
        s.direccion = d.direccion().trim();
        s.ciudad = d.ciudad().trim();
        s.telefono = d.telefono() == null ? "" : d.telefono().trim();
    }
}
