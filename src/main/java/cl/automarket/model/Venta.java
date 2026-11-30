package cl.automarket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "ventas")
public class Venta {
    @Id public String id;
    public String vehiculoId;
    public String usuarioId;
    public String vendedorId;
    public Integer idSucursal;
    public BigDecimal precioFinal;
    public Instant fecha = Instant.now();
}
