package tn.esprit.ateliers;

import static org.assertj.core.api.Assertions.*;
import static tn.esprit.ateliers.ApiModels.*;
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
@ActiveProfiles("test")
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
}

