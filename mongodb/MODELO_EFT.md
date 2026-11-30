# Modelo documental MongoDB — AutoMarket

## Base `automarket_fullstack`

- **usuarios** (`UserAccount`): `_id`, `nombre`, `email` (índice único), `passwordHash` (BCrypt), `rol` (`ADMIN` / `CLIENTE`). Las cuentas autenticadas son independientes de los clientes comerciales.
- **sesiones_refresh**: sesiones de renovación con hash SHA-256 de token y expiración; el nombre concreto de la colección lo determina `@Document` en `RefreshSession`.
- **vehiculos** (`Vehicle`): `_id`, marca, modelo, año, transmisión, km, combustible, precio, estado, imagen, destacado, VIN (índice único disperso), color, tipoVehiculo, idSucursal y estadoInventario.
- **clientes** (`Customer`): `_id`, `idCliente` (identificador comercial único), nombre, apellido, correoElectronico, teléfono y dirección.

## Base `automarket_contactos`

- **consultas**: documentos de mensajes con nombre, correo, comentario, fecha e identificador; entidad `ContactMessage` del microservicio de consultas. No depende de la colección `usuarios` para almacenar mensajes.

## Relaciones y validación

No se utilizan claves foráneas SQL, porque MongoDB es documental. Las referencias a clientes y vehículos de ventas/reservas existentes son referencias lógicas; el servicio revisa las asociaciones en colecciones disponibles antes de permitir ciertas eliminaciones. `idSucursal` está modelado como referencia lógica a una sucursal, no como una relación formal impuesta por MongoDB. No se afirma una integridad referencial automática donde no existe.

El backend utiliza `spring.data.mongodb.auto-index-creation=true`. La clase `DataSeeder` inicializa vehículos solo cuando la colección está vacía, el administrador solo si no existe y `DemoDataSeeder` carga datos ficticios solo con `DEMO_DATA_ENABLED=true`.

## Seguridad

Nunca guardar claves en texto plano, subir archivos `.env` reales ni importar los datos de AWS al paquete Docker. Las contraseñas de cuentas de acceso se almacenan con BCrypt.
