package cl.automarket.api;

import cl.automarket.model.Sucursal;
import cl.automarket.repo.SucursalRepository;
import cl.automarket.repo.VehicleRepository;
import cl.automarket.repo.VendedorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SucursalControllerTest {
    @Test
    void cantidadVehiculosSeCalculaDesdeInventario() {
        SucursalRepository sucursales = mock(SucursalRepository.class);
        VehicleRepository vehiculos = mock(VehicleRepository.class);
        VendedorRepository vendedores = mock(VendedorRepository.class);
        Sucursal sucursal = new Sucursal();
        sucursal.idSucursal = 5;
        sucursal.nombre = "Centro";

        when(sucursales.findAll()).thenReturn(List.of(sucursal));
        when(vehiculos.countByIdSucursal(5)).thenReturn(12L);
        when(vehiculos.countByIdSucursalAndEstadoInventario(5, "DISPONIBLE")).thenReturn(7L);

        var result = new SucursalController(sucursales, vehiculos, vendedores).all();

        assertEquals(12L, result.get(0).cantidadVehiculos());
        assertEquals(7L, result.get(0).disponibles());
    }

    @Test
    void rechazaSucursalConIdentificadorDuplicado() {
        SucursalRepository sucursales = mock(SucursalRepository.class);
        when(sucursales.existsByIdSucursal(5)).thenReturn(true);
        var controller = new SucursalController(sucursales,
                mock(VehicleRepository.class), mock(VendedorRepository.class));
        var input = new SucursalController.Input(5, "Centro", "Calle 1", "Santiago", "1234");

        assertThrows(ResponseStatusException.class, () -> controller.create(input));
        verify(sucursales, never()).save(any());
    }
}
