package cl.automarket.service;

import cl.automarket.model.Reserva;
import cl.automarket.repo.ReservaRepository;
import cl.automarket.repo.VentaRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.Instant;

@Service
public class ReservaVencimientoService {
    private final ReservaRepository reservas;
    private final VentaRepository ventas;
    private final MongoTemplate mongo;

    public ReservaVencimientoService(ReservaRepository reservas, VentaRepository ventas, MongoTemplate mongo) {
        this.reservas = reservas; this.ventas = ventas; this.mongo = mongo;
    }

    @Scheduled(fixedDelay = 60000)
    public void vencerReservas() {
        Instant now = Instant.now();
        for (Reserva reserva : reservas.findAll()) {
            if (!"ACTIVA".equals(reserva.estado) || reserva.venceEn == null || reserva.venceEn.isAfter(now)) continue;
            Query active = Query.query(Criteria.where("_id").is(reserva.id).and("estado").is("ACTIVA"));
            var updated = mongo.updateFirst(active, new Update().set("estado", "FINALIZADA"), Reserva.class);
            if (updated.getModifiedCount() == 0) continue;
            boolean otraActiva = reservas.findAll().stream().anyMatch(r -> reserva.vehiculoId.equals(r.vehiculoId) && "ACTIVA".equals(r.estado));
            boolean vendido = ventas.findAll().stream().anyMatch(v -> reserva.vehiculoId.equals(v.vehiculoId));
            if (!otraActiva && !vendido) {
                Query vehicle = Query.query(Criteria.where("_id").is(reserva.vehiculoId).and("estadoInventario").is("RESERVADO"));
                mongo.updateFirst(vehicle, new Update().set("estadoInventario", "DISPONIBLE"), "vehiculos");
            }
        }
    }
}
