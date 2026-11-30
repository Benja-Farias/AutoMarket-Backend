package cl.automarket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "sucursales")
public class Sucursal {
    @Id public String id;
    @Indexed(unique = true) public Integer idSucursal;
    public String nombre;
    public String direccion;
    public String ciudad;
    public String telefono;
}
