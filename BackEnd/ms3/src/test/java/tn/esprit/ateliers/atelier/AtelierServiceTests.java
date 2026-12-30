package tn.esprit.ateliers.atelier;

import static tn.esprit.ateliers.dto.AtelierDtos.*;
import static tn.esprit.ateliers.dto.PlanificationDtos.*;
import static tn.esprit.ateliers.dto.ReservationDtos.*;

import static org.assertj.core.api.Assertions.*;
import java.net.URI;
import java.net.http.*;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"local", "test"})
class AtelierServiceTests {
    @Autowired AtelierService service;
    @Value("${local.server.port}") int port;

    private Atelier create(int capacity) {
        var start=LocalDateTime.now().plusDays(2);
        return service.create(new AtelierInput("Atelier Java",UUID.randomUUID(),UUID.randomUUID(),"Salle A",start,start.plusHours(2),capacity));
    }
    @Test @Transactional
    void bookingHonoursCapacityAndCancellationReleasesPlace() {
        Atelier a=create(1);
        var first=service.reserve(new ReservationInput(a.id,UUID.randomUUID()));
        assertThatThrownBy(() -> service.reserve(new ReservationInput(a.id,UUID.randomUUID())))
            .isInstanceOfSatisfying(ResponseStatusException.class,e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        service.updateReservation(first.id(),new ReservationPatch(Reservation.Statut.ANNULEE));
        var second=service.reserve(new ReservationInput(a.id,UUID.randomUUID()));
        assertThat(second.statut()).isEqualTo(Reservation.Statut.CONFIRMEE);
        assertThatThrownBy(() -> service.updateReservation(first.id(),new ReservationPatch(Reservation.Statut.CONFIRMEE)))
            .isInstanceOf(ResponseStatusException.class);
    }
    @Test @Transactional
    void duplicateBookingIsRejected() {
        Atelier a=create(4); UUID student=UUID.randomUUID();
        service.reserve(new ReservationInput(a.id,student));
        assertThatThrownBy(() -> service.reserve(new ReservationInput(a.id,student)))
            .isInstanceOfSatisfying(ResponseStatusException.class,e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }
    @Test @Transactional
    void capacityCannotBeReducedBelowConfirmedBookings() {
        Atelier a=create(2);
        service.reserve(new ReservationInput(a.id,UUID.randomUUID()));
        service.reserve(new ReservationInput(a.id,UUID.randomUUID()));
        assertThatThrownBy(() -> service.update(a.id,new AtelierPatch(null,null,null,null,null,null,1)))
            .isInstanceOf(ResponseStatusException.class);
    }
    @Test @Transactional
    void deletingWorkshopRequiresRemovingReservations() {
        Atelier a=create(2); var r=service.reserve(new ReservationInput(a.id,UUID.randomUUID()));
        assertThatThrownBy(() -> service.delete(a.id)).isInstanceOf(ResponseStatusException.class);
        service.deleteReservation(r.id()); service.delete(a.id);
        assertThatThrownBy(() -> service.get(a.id)).isInstanceOfSatisfying(ResponseStatusException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
    @Test
    void invalidWorkshopBodyReturns400() throws Exception {
        var request=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/v1/ateliers"))
            .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString("{}" )).build();
        assertThat(HttpClient.newHttpClient().send(request,HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(400);
    }
    @Test
    void reservationCanBeReadAndChangedAcrossTransactions() {
        Atelier a=create(2);
        var r=service.reserve(new ReservationInput(a.id,UUID.randomUUID()));
        try {
            assertThat(service.reservation(r.id()).atelierId()).isEqualTo(a.id);
            assertThat(service.updateReservation(r.id(),new ReservationPatch(Reservation.Statut.ANNULEE)).statut())
                .isEqualTo(Reservation.Statut.ANNULEE);
        } finally {
            service.deleteReservation(r.id()); service.delete(a.id);
        }
    }
    @Test
    void reversedDatesAreRejected() {
        var start=LocalDateTime.now().plusDays(2);
        assertThatThrownBy(() -> service.create(new AtelierInput("Java",UUID.randomUUID(),UUID.randomUUID(),"A",start,start.minusHours(1),10)))
            .isInstanceOfSatisfying(ResponseStatusException.class,e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
    @Test @Transactional
    void planningAvoidsConflictsAndReschedulingKeepsBookings() {
        Salle small = service.saveSalle(null, new SalleInput("Petite", 2));
        Salle large = service.saveSalle(null, new SalleInput("Grande", 5));
        Atelier first = create(2);
        var booking = service.reserve(new ReservationInput(first.id, UUID.randomUUID()));
        var start = first.debut.plusHours(4);
        var candidate = new Planification(java.util.List.of(new Plage(start, start.plusHours(1))));
        var slot = service.planifier(first.id, candidate, false);
        assertThat(slot.salleId()).isEqualTo(small.id);
        assertThat(service.creneau(slot.id())).isEqualTo(slot);
        assertThat(service.reservation(booking.id()).creneauId()).isEqualTo(slot.id());

        Atelier second = create(2);
        assertThat(service.planifier(second.id, candidate, false).salleId()).isEqualTo(large.id);
        assertThatThrownBy(() -> service.planifier(first.id, candidate, true))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));

        var later = start.plusDays(1);
        var replacement = service.planifier(first.id,
                new Planification(java.util.List.of(new Plage(later, later.plusHours(1)))), true);
        assertThat(replacement.id()).isEqualTo(slot.id());
        assertThat(replacement.debut()).isEqualTo(later);
        assertThat(service.reservation(booking.id()).creneauId()).isEqualTo(slot.id());
    }

    @Test @Transactional
    void attendanceRequiresFinishedWorkshopAndConfirmedReservations() {
        Atelier atelier = create(2);
        UUID student = UUID.randomUUID();
        var present = service.reserve(new ReservationInput(atelier.id, student));
        var absent = service.reserve(new ReservationInput(atelier.id, UUID.randomUUID()));
        var attendance = new Presences(java.util.Set.of(student));
        assertThatThrownBy(() -> service.validerPresences(atelier.id, attendance))
                .isInstanceOf(ResponseStatusException.class);

        atelier.debut = LocalDateTime.now().minusHours(2);
        atelier.fin = LocalDateTime.now().minusHours(1);
        assertThatThrownBy(() -> service.validerPresences(atelier.id, new Presences(java.util.Set.of(UUID.randomUUID()))))
                .isInstanceOf(ResponseStatusException.class);
        var completed = service.validerPresences(atelier.id, attendance).presencesValideesLe;
        assertThat(completed).isNotNull();
        assertThat(service.validerPresences(atelier.id, attendance).presencesValideesLe).isEqualTo(completed);
        assertThat(service.reservation(present.id()).presence()).isEqualTo(Reservation.Presence.PRESENT);
        assertThat(service.reservation(absent.id()).presence()).isEqualTo(Reservation.Presence.ABSENT);
        assertThatThrownBy(() -> service.deleteReservation(present.id()))
                .isInstanceOf(ResponseStatusException.class);
    }
}
