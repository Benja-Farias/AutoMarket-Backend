package cl.automarket.api;

import cl.automarket.model.*;
import cl.automarket.repo.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping({"/api/admin/ventas", "/api/v1/admin/ventas"})
@SecurityRequirement(name = "bearerAuth")
public class VentaController {
    private final VentaRepository ventas;
    private final VehicleRepository vehiculos;
    private final UserRepository usuarios;
    private final VendedorRepository vendedores;
    private final ReservaRepository reservas;

    public VentaController(VentaRepository ventas, VehicleRepository vehiculos,
                           UserRepository usuarios, VendedorRepository vendedores,
                           ReservaRepository reservas) {
        this.ventas = ventas;
        this.vehiculos = vehiculos;
        this.usuarios = usuarios;
        this.vendedores = vendedores;
        this.reservas = reservas;
    }

    public record Input(@NotBlank String vehiculoId, @NotBlank String usuarioId,
                        @NotBlank String vendedorId, @NotNull @DecimalMin("1") BigDecimal precioFinal) {}

    @GetMapping public List<Venta> all() { return ventas.findAll(); }

    @PostMapping public ResponseEntity<Venta> create(@Valid @RequestBody Input d) {
        Vehicle v = vehiculos.findById(d.vehiculoId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehículo inexistente"));
        if (!"DISPONIBLE".equals(v.estadoInventario) && v.estadoInventario != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El vehículo no está disponible");
        }
        if (ventas.findAll().stream().anyMatch(s -> v.id.equals(s.vehiculoId))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El vehículo ya tiene una venta");
        }
        if (!usuarios.existsById(d.usuarioId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usuario comprador inexistente");
        }
        Vendedor vendedor = vendedores.findById(d.vendedorId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vendedor inexistente"));
        if (v.idSucursal == null || !v.idSucursal.equals(vendedor.idSucursal)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehículo y vendedor deben pertenecer a la misma sucursal");
        }
        Venta sale = new Venta();
        sale.vehiculoId = v.id;
        sale.usuarioId = d.usuarioId();
        sale.vendedorId = vendedor.id;
        sale.idSucursal = v.idSucursal;
        sale.precioFinal = d.precioFinal();
        Venta saved = ventas.save(sale);
        v.estadoInventario = "VENDIDO";
        vehiculos.save(v);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}") public Venta update(@PathVariable String id, @Valid @RequestBody Input d) {
        Venta sale = find(id);
        if (!sale.vehiculoId.equals(d.vehiculoId()) || !sale.usuarioId.equals(d.usuarioId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede cambiar el vehículo ni el comprador de una venta");
        }
        Vendedor v = vendedores.findById(d.vendedorId()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vendedor inexistente"));
        if (!v.idSucursal.equals(sale.idSucursal)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El vendedor debe pertenecer a la sucursal de la venta");
        }
        sale.vendedorId = v.id;
        sale.precioFinal = d.precioFinal();
        return ventas.save(sale);
    }

    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) {
        Venta sale = find(id);
        ventas.delete(sale);
        vehiculos.findById(sale.vehiculoId).ifPresent(v -> {
            boolean reserved = reservas.findAll().stream().anyMatch(r -> v.id.equals(r.vehiculoId) && "ACTIVA".equals(r.estado));
            v.estadoInventario = reserved ? "RESERVADO" : "DISPONIBLE";
            vehiculos.save(v);
        });
        return ResponseEntity.noContent().build();
    }

    private Venta find(String id) {
        return ventas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Venta no encontrada"));
    }
}
