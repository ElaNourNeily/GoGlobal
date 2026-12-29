package tn.esprit.ateliers;

import static tn.esprit.ateliers.ApiModels.*;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class AtelierController {
    private final AtelierService service;
    public AtelierController(AtelierService service) { this.service=service; }
    @GetMapping("/api/v1/ateliers")
    public Page<Atelier> list(Pageable page) { return service.list(page); }
    @GetMapping("/api/v1/ateliers/{id}")
    public Atelier get(@PathVariable UUID id) { return service.get(id); }
    @PostMapping("/api/v1/ateliers")
    public ResponseEntity<Atelier> create(@Valid @RequestBody AtelierInput input) {
        Atelier a=service.create(input);
        return ResponseEntity.created(URI.create("/api/v1/ateliers/"+a.id)).body(a);
    }
    @PatchMapping("/api/v1/ateliers/{id}")
    public Atelier update(@PathVariable UUID id,@Valid @RequestBody AtelierPatch patch) { return service.update(id,patch); }
    @DeleteMapping("/api/v1/ateliers/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) { service.delete(id); }
    @GetMapping("/api/v1/reservations")
    public Page<ReservationView> reservations(Pageable page) { return service.reservations(page); }
    @GetMapping("/api/v1/reservations/{id}")
    public ReservationView reservation(@PathVariable UUID id) { return service.reservation(id); }
    @PostMapping("/api/v1/reservations")
    public ResponseEntity<ReservationView> reserve(@Valid @RequestBody ReservationInput input) {
        var r=service.reserve(input);
        return ResponseEntity.created(URI.create("/api/v1/reservations/"+r.id())).body(r);
    }
    @PatchMapping("/api/v1/reservations/{id}")
    public ReservationView updateReservation(@PathVariable UUID id,@Valid @RequestBody ReservationPatch p) { return service.updateReservation(id,p); }
    @DeleteMapping("/api/v1/reservations/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReservation(@PathVariable UUID id) { service.deleteReservation(id); }
    @GetMapping("/internal/v1/ateliers/{id}/statut")
    public AtelierStatus status(@PathVariable UUID id) {
        Atelier a=service.get(id); LocalDateTime now=LocalDateTime.now();
        return new AtelierStatus(id,now.isBefore(a.debut)?"PLANIFIE":now.isBefore(a.fin)?"EN_COURS":"TERMINE");
    }
}
