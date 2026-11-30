package cl.automarket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "reservas")
public class Reserva {
    @Id public String id;
    public String vehiculoId;
    public String usuarioId;
    public Instant fecha = Instant.now();
    public Instant venceEn;
    public String estado = "ACTIVA";
}
