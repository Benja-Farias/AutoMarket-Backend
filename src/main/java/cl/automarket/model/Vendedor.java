package cl.automarket.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "vendedores")
public class Vendedor {
    @Id public String id;
    public String nombre;
    public String apellido;
    @Indexed(unique = true) public String correo;
    public String telefono;
    public Integer idSucursal;
}
