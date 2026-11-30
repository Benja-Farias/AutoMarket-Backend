package cl.automarket.api;

import cl.automarket.model.Vendedor;
import cl.automarket.repo.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping({"/api/admin/vendedores", "/api/v1/admin/vendedores"})
@SecurityRequirement(name = "bearerAuth")
public class VendedorController {
    private final VendedorRepository vendedores;
    private final SucursalRepository sucursales;
    private final VentaRepository ventas;

    public VendedorController(VendedorRepository vendedores, SucursalRepository sucursales,
                              VentaRepository ventas) {
        this.vendedores = vendedores;
        this.sucursales = sucursales;
        this.ventas = ventas;
    }

    public record Input(@NotBlank @Size(max=100) String nombre,
                        @NotBlank @Size(max=100) String apellido,
                        @NotBlank @Email String correo,
                        @Size(max=30) String telefono,
                        @NotNull @Min(1) Integer idSucursal) {}

    @GetMapping public List<Vendedor> all() { return vendedores.findAll(); }

    @PostMapping public ResponseEntity<Vendedor> create(@Valid @RequestBody Input d) {
        checkBranch(d.idSucursal());
        String email = d.correo().trim().toLowerCase();
        if (vendedores.existsByCorreo(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Correo de vendedor duplicado");
        }
        Vendedor v = new Vendedor(); fill(v, d);
        return ResponseEntity.status(HttpStatus.CREATED).body(vendedores.save(v));
    }

    @PutMapping("/{id}") public Vendedor update(@PathVariable String id, @Valid @RequestBody Input d) {
        Vendedor v = find(id);
        checkBranch(d.idSucursal());
        String email = d.correo().trim().toLowerCase();
        vendedores.findAll().stream().filter(x -> email.equals(x.correo) && !Objects.equals(v.id, x.id))
                .findFirst().ifPresent(x -> { throw new ResponseStatusException(HttpStatus.CONFLICT, "Correo duplicado"); });
        fill(v, d);
        return vendedores.save(v);
    }

    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) {
        Vendedor v = find(id);
        if (ventas.findAll().stream().anyMatch(s -> id.equals(s.vendedorId))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El vendedor tiene ventas asociadas");
        }
        vendedores.delete(v);
        return ResponseEntity.noContent().build();
    }

    private Vendedor find(String id) {
        return vendedores.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Vendedor no encontrado"));
    }
    private void checkBranch(Integer id) {
        if (!sucursales.existsByIdSucursal(id)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sucursal no existe");
        }
    }
    private void fill(Vendedor v, Input d) {
        v.nombre = d.nombre().trim(); v.apellido = d.apellido().trim();
        v.correo = d.correo().trim().toLowerCase();
        v.telefono = d.telefono() == null ? "" : d.telefono().trim();
        v.idSucursal = d.idSucursal();
    }
}
