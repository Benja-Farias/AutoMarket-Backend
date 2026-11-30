# Modelo documental — Nuevas secciones de gestión

Base principal: `automarket_fullstack`.

| Colección | Clave o vínculo | Uso |
|---|---|---|
| `usuarios` | `_id`, email único | Cuentas de login; listar sin `passwordHash` |
| `vehiculos` | `_id`, VIN único, `idSucursal` numérico | Inventario y catálogo público |
| `sucursales` | `_id`, `idSucursal` único | Nombre, ciudad, dirección y teléfono |
| `vendedores` | `_id`, correo único, `idSucursal` | Personal comercial |
| `ventas` | `_id`, `vehiculoId`, `usuarioId`, `vendedorId`, `idSucursal` | Ventas con precio y fecha |
| `reservas` | `_id`, `vehiculoId`, `usuarioId`, `venceEn`, `estado` | Reservas de vehículos |
| `clientes` | existente | Colección comercial histórica; ya no se muestra en el panel |

`cantidadVehiculos` y `disponibles` se calculan mediante consultas a `vehiculos`; **no se almacenan ni duplican en `sucursales`**.

Reglas: cuenta ADMIN obligatoria para todos los endpoints `/api/admin/...`; los roles CLIENTE no pueden acceder. Se impide borrar sucursales con vehículos o vendedores; vendedores con ventas; y vehículos asociados a ventas o reservas. La capa de negocio marca `VENDIDO` o `RESERVADO` según operaciones. Evitar usar este prototipo para ventas reales simultáneas: la coordinación de cambios entre colecciones no es transaccional y requeriría transacciones MongoDB en un replica set para concurrencia fuerte.

Los mensajes de contacto se gestionan exclusivamente por `automarket_contactos` mediante Nginx, conservando el Swagger único en el backend principal.
