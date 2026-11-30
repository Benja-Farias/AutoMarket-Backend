package cl.automarket.api;

import cl.automarket.model.*;
import cl.automarket.repo.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping({"/api/admin/reservas", "/api/v1/admin/reservas"})
@SecurityRequirement(name = "bearerAuth")
public class ReservaController {
    private final ReservaRepository reservas;
    private final VehicleRepository vehiculos;
    private final UserRepository usuarios;
    private final VentaRepository ventas;

    public ReservaController(ReservaRepository reservas, VehicleRepository vehiculos,
                             UserRepository usuarios, VentaRepository ventas) {
        this.reservas = reservas;
        this.vehiculos = vehiculos;
        this.usuarios = usuarios;
        this.ventas = ventas;
    }

    public record Input(@NotBlank String vehiculoId, @NotBlank String usuarioId,
                        @NotNull Instant venceEn, @NotBlank @Pattern(regexp="ACTIVA|CANCELADA|FINALIZADA") String estado) {}

    @GetMapping public List<Reserva> all() { return reservas.findAll(); }

    @PostMapping public ResponseEntity<Reserva> create(@Valid @RequestBody Input d) {
        if (!"ACTIVA".equals(d.estado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La reserva debe comenzar ACTIVA");
        }
        if (!d.venceEn().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de vencimiento debe ser futura");
        }
        Vehicle v = vehicle(d.vehiculoId());
        if ("VENDIDO".equals(v.estadoInventario) || "RESERVADO".equals(v.estadoInventario)
                || ventas.findAll().stream().anyMatch(s -> v.id.equals(s.vehiculoId))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehículo no disponible para reservar");
        }
        if (!usuarios.existsById(d.usuarioId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usuario no existe");
        }
        Reserva r = new Reserva();
        r.vehiculoId = d.vehiculoId(); r.usuarioId = d.usuarioId();
        r.venceEn = d.venceEn(); r.estado = "ACTIVA";
        Reserva saved = reservas.save(r);
        v.estadoInventario = "RESERVADO";
        vehiculos.save(v);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}") public Reserva update(@PathVariable String id, @Valid @RequestBody Input d) {
        Reserva r = find(id);
        if (!r.vehiculoId.equals(d.vehiculoId()) || !r.usuarioId.equals(d.usuarioId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede cambiar vehículo ni usuario de una reserva");
        }
        if (!"ACTIVA".equals(r.estado) && "ACTIVA".equals(d.estado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede reactivar una reserva cerrada");
        }
        if ("ACTIVA".equals(d.estado()) && !d.venceEn().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vencimiento debe ser futuro");
        }
        r.venceEn = d.venceEn(); r.estado = d.estado();
        Reserva saved = reservas.save(r);
        syncInventory(r.vehiculoId);
        return saved;
    }

    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) {
        Reserva r = find(id);
        reservas.delete(r);
        syncInventory(r.vehiculoId);
        return ResponseEntity.noContent().build();
    }

    private void syncInventory(String vehicleId) {
        vehiculos.findById(vehicleId).ifPresent(v -> {
            if (ventas.findAll().stream().anyMatch(s -> vehicleId.equals(s.vehiculoId))) {
                v.estadoInventario = "VENDIDO";
            } else if (reservas.findAll().stream().anyMatch(r -> vehicleId.equals(r.vehiculoId) && "ACTIVA".equals(r.estado))) {
                v.estadoInventario = "RESERVADO";
            } else {
                v.estadoInventario = "DISPONIBLE";
            }
            vehiculos.save(v);
        });
    }

    private Reserva find(String id) {
        return reservas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserva no encontrada"));
    }

    private Vehicle vehicle(String id) {
        return vehiculos.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehículo inexistente"));
    }
}
