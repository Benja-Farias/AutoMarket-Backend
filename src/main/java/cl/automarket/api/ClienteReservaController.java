package cl.automarket.api;

import cl.automarket.model.*;
import cl.automarket.repo.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/mis-reservas")
@SecurityRequirement(name = "bearerAuth")
public class ClienteReservaController {
    private final UserRepository users;
    private final ReservaRepository reservas;
    private final MongoTemplate mongo;

    public ClienteReservaController(UserRepository users, ReservaRepository reservas, MongoTemplate mongo) {
        this.users = users; this.reservas = reservas; this.mongo = mongo;
    }

    @GetMapping
    public List<Reserva> mine(Authentication auth) {
        String id = user(auth).id;
        return reservas.findAll().stream().filter(r -> id.equals(r.usuarioId)).toList();
    }

    public record ReservaInput(String vehiculoId) {}

    @PostMapping
    public ResponseEntity<Reserva> create(@RequestBody ReservaInput input, Authentication auth) {
        UserAccount user = user(auth);
        if (input == null || input.vehiculoId() == null || input.vehiculoId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un vehículo");
        }
        Query match = Query.query(Criteria.where("_id").is(input.vehiculoId())
                .and("estadoInventario").in("DISPONIBLE", null));
        Vehicle claimed = mongo.findAndModify(match, new Update().set("estadoInventario", "RESERVADO"),
                FindAndModifyOptions.options().returnNew(true), Vehicle.class);
        if (claimed == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Vehículo no disponible para reservar");
        try {
            Reserva r = new Reserva();
            r.vehiculoId = claimed.id; r.usuarioId = user.id;
            r.fecha = Instant.now(); r.venceEn = r.fecha.plus(Duration.ofDays(3)); r.estado = "ACTIVA";
            return ResponseEntity.status(HttpStatus.CREATED).body(reservas.save(r));
        } catch (RuntimeException e) {
            mongo.updateFirst(Query.query(Criteria.where("_id").is(claimed.id).and("estadoInventario").is("RESERVADO")),
                    new Update().set("estadoInventario", "DISPONIBLE"), Vehicle.class);
            throw e;
        }
    }

    private UserAccount user(Authentication auth) {
        if (auth == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return users.findByEmail(auth.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
