package tn.esprit.ateliers.web;

import static tn.esprit.ateliers.dto.ReservationDtos.*;
import tn.esprit.ateliers.atelier.AtelierService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
class ReservationController {
    private final AtelierService service;

    ReservationController(AtelierService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/reservations")
    public Page<ReservationView> reservations(@ParameterObject Pageable page) {
        return service.reservations(PageSort.validate(page, "id", "atelierId", "etudiantId", "statut", "presence", "version", "creneauId"));
    }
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
}
