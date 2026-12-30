package tn.esprit.ateliers.atelier;

import static tn.esprit.ateliers.dto.AtelierDtos.*;
import static tn.esprit.ateliers.dto.PlanificationDtos.*;
import static tn.esprit.ateliers.dto.ReservationDtos.*;
import tn.esprit.ateliers.catalogue.FormationVerifier;
import tn.esprit.ateliers.events.WorkshopOutbox;

import static tn.esprit.ateliers.atelier.Reservation.Statut.CONFIRMEE;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Comparator;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class AtelierService {
    private final AtelierRepository ateliers;
    private final ReservationRepository reservations;
    private final FormationVerifier formations;
    private final SalleRepository salles;
    private final CreneauRepository creneaux;
    private final EntityManager entities;
    private final WorkshopOutbox workshopOutbox;

    public AtelierService(AtelierRepository ateliers, ReservationRepository reservations,
            FormationVerifier formations, SalleRepository salles, CreneauRepository creneaux,
            EntityManager entities, WorkshopOutbox workshopOutbox) {
        this.ateliers = ateliers;
        this.reservations = reservations;
        this.formations = formations;
        this.salles = salles;
        this.creneaux = creneaux;
        this.entities = entities;
        this.workshopOutbox = workshopOutbox;
    }
    @Transactional(readOnly=true)
    public Page<AtelierView> list(Pageable pageable) { return ateliers.findAll(pageable).map(AtelierService::view); }
    @Transactional(readOnly=true)
    Atelier get(UUID id) { return ateliers.findById(id).orElseThrow(() -> missing("Atelier")); }
    @Transactional(readOnly = true)
    public AtelierView atelier(UUID id) { return view(get(id)); }

    @Transactional(readOnly = true)
    public AtelierStatus status(UUID id) {
        Atelier atelier = get(id);
        LocalDateTime now = LocalDateTime.now();
        String status = now.isBefore(atelier.debut) ? "PLANIFIE"
                : now.isBefore(atelier.fin) ? "EN_COURS" : "TERMINE";
        return new AtelierStatus(id, status);
    }

    private Atelier lock(UUID id) { return ateliers.lockById(id).orElseThrow(() -> missing("Atelier")); }
    public AtelierView createAtelier(AtelierInput input) { return view(create(input)); }

    Atelier create(AtelierInput input) {
        validateDates(input.debut(), input.fin());
        formations.verify(input.formationRef());
        Atelier a = new Atelier();
        a.titre=input.titre().trim(); a.formationRef=input.formationRef(); a.responsableId=input.responsableId();
        a.salle=input.salle().trim(); a.debut=input.debut(); a.fin=input.fin(); a.capacite=input.capacite();
        validateRoom(a);
        return ateliers.save(a);
    }
    public AtelierView updateAtelier(UUID id, AtelierPatch patch) {
        Atelier atelier = update(id, patch);
        ateliers.flush();
        return view(atelier);
    }

    Atelier update(UUID id, AtelierPatch p) {
        Atelier a=lock(id);
        if (!a.debut.isAfter(LocalDateTime.now())) throw conflict("Atelier deja commence");
        boolean changePlanning = p.salle() != null || p.debut() != null || p.fin() != null;
        if (changePlanning && creneaux.findByAtelierId(id).isPresent()) {
            throw conflict("Utiliser la replanification pour modifier un creneau");
        }
        if (p.titre()!=null) { if(p.titre().isBlank()) throw bad("Titre vide"); a.titre=p.titre().trim(); }
        if (p.salle()!=null) { if(p.salle().isBlank()) throw bad("Salle vide"); a.salle=p.salle().trim(); }
        if (p.formationRef()!=null && !p.formationRef().equals(a.formationRef)) {
            formations.verify(p.formationRef()); a.formationRef=p.formationRef();
        }
        if (p.responsableId()!=null) a.responsableId=p.responsableId();
        if (p.debut()!=null) a.debut=p.debut();
        if (p.fin()!=null) a.fin=p.fin();
        if (p.capacite()!=null) a.capacite=p.capacite();
        validateDates(a.debut,a.fin);
        if (a.capacite<reservations.countByAtelierIdAndStatut(id,CONFIRMEE)) throw conflict("Capacite inferieure aux reservations confirmees");
        validateRoom(a);
        return a;
    }
    public void delete(UUID id) {
        Atelier a=lock(id);
        if (reservations.existsByAtelierId(id)) throw conflict("Supprimer les reservations avant l'atelier");
        if (a.presencesValideesLe != null) throw conflict("Presences deja validees");
        creneaux.findByAtelierId(id).ifPresent(creneaux::delete);
        ateliers.delete(a);
    }
    @Transactional(readOnly=true)
    public Page<ReservationView> reservations(Pageable p) { return reservations.findAll(p).map(AtelierService::view); }
    @Transactional(readOnly=true)
    public ReservationView reservation(UUID id) { return view(findReservation(id)); }
    private Reservation findReservation(UUID id) { return reservations.findById(id).orElseThrow(() -> missing("Reservation")); }
    public ReservationView reserve(ReservationInput input) {
        Atelier a=lock(input.atelierId());
        if(reservations.existsByAtelierIdAndEtudiantId(a.id,input.etudiantId())) throw conflict("Reservation existante; modifier son statut pour la reactiver");
        ensurePlace(a);
        Reservation r=new Reservation(); r.atelier=a; r.etudiantId=input.etudiantId(); r.statut=CONFIRMEE;
        r.creneau = creneaux.findByAtelierId(a.id).orElse(null);
        if (input.creneauId() != null && (r.creneau == null || !input.creneauId().equals(r.creneau.id))) {
            throw conflict("Le creneau ne correspond pas a cet atelier");
        }
        return view(reservations.save(r));
    }
    public ReservationView updateReservation(UUID id, ReservationPatch p) {
        Reservation r=findReservation(id);
        Atelier a=lock(r.atelier.getId());
        entities.refresh(r);
        if (a.presencesValideesLe != null) throw conflict("Presences deja validees");
        if(r.statut!=p.statut() && p.statut()==CONFIRMEE) ensurePlace(a);
        r.statut=p.statut();
        return view(r);
    }
    public void deleteReservation(UUID id) {
        Reservation r = findReservation(id);
        Atelier a = lock(r.atelier.getId());
        entities.refresh(r);
        if (a.presencesValideesLe != null) throw conflict("Presences deja validees");
        reservations.delete(r);
    }
    @Transactional(readOnly = true)
    public Page<SalleView> salles(Pageable page) {
        return salles.findAll(page).map(AtelierService::view);
    }

    @Transactional(readOnly = true)
    public SalleView salle(UUID id) {
        return view(salles.findById(id).orElseThrow(() -> missing("Salle")));
    }

    public SalleView enregistrerSalle(UUID id, SalleInput input) { return view(saveSalle(id, input)); }

    Salle saveSalle(UUID id, SalleInput input) {
        var rooms = salles.lockAll();
        Salle room = id == null ? new Salle() : rooms.stream()
                .filter(s -> s.id.equals(id)).findFirst().orElseThrow(() -> missing("Salle"));
        String name = input.nom().trim();
        if (rooms.stream().anyMatch(s -> s != room && s.nom.equalsIgnoreCase(name))) {
            throw conflict("Nom de salle deja utilise");
        }
        if (id != null && creneaux.existsBySalleId(id)
                && (!room.nom.equals(name) || input.capacite() < room.capacite)) {
            throw conflict("Salle referencee par un creneau");
        }
        room.nom = name;
        room.capacite = input.capacite();
        return salles.save(room);
    }

    public void deleteSalle(UUID id) {
        Salle room = salles.lockAll().stream().filter(s -> s.id.equals(id))
                .findFirst().orElseThrow(() -> missing("Salle"));
        if (creneaux.existsBySalleId(id)) throw conflict("Salle referencee par un creneau");
        salles.delete(room);
    }

    @Transactional(readOnly = true)
    public CreneauView creneau(UUID id) {
        Creneau slot = creneaux.findById(id).orElseThrow(() -> missing("Creneau"));
        return view(slot, slot.atelier);
    }

    @Transactional(readOnly = true)
    public CreneauView creneauAtelier(UUID atelierId) {
        Atelier atelier = get(atelierId);
        Creneau slot = creneaux.findByAtelierId(atelierId).orElseThrow(() -> missing("Creneau"));
        return view(slot, atelier);
    }

    public CreneauView planifier(UUID id, Planification input, boolean remplacer) {
        Atelier atelier = lock(id);
        if (!atelier.debut.isAfter(LocalDateTime.now())) throw conflict("Atelier deja commence");
        var current = creneaux.findByAtelierId(id);
        if (remplacer != current.isPresent()) {
            throw conflict(remplacer ? "Atelier sans creneau a remplacer" : "Atelier deja planifie");
        }
        for (Plage plage : input.plages()) validateDates(plage.debut(), plage.fin());

        // Lock the inventory until commit so concurrent planners cannot take the same room.
        var rooms = salles.lockAll().stream().filter(s -> s.capacite >= atelier.capacite)
                .sorted(Comparator.comparingInt((Salle s) -> s.capacite).thenComparing(s -> s.nom)).toList();
        var plages = input.plages().stream().sorted(Comparator.comparing(Plage::debut)
                .thenComparing(Plage::fin)).toList();
        for (Plage plage : plages) {
            for (Salle room : rooms) {
                boolean overlapsCancelledSlot = remplacer && plage.debut().isBefore(atelier.fin)
                        && plage.fin().isAfter(atelier.debut);
                if (overlapsCancelledSlot && room.nom.equalsIgnoreCase(atelier.salle)) continue;
                if (ateliers.countOverlaps(id, room.nom, plage.debut(), plage.fin()) == 0) {
                    Creneau slot = current.orElseGet(() -> new Creneau(atelier));
                    slot.salle = room;
                    atelier.salle = room.nom;
                    atelier.debut = plage.debut();
                    atelier.fin = plage.fin();
                    creneaux.save(slot);
                    for (Reservation booking : reservations.findAllByAtelierId(id)) booking.creneau = slot;
                    return view(slot, atelier);
                }
            }
        }
        throw conflict("Aucun creneau disponible avec une salle de capacite suffisante");
    }

    public AtelierView enregistrerPresences(UUID id, Presences input) {
        Atelier atelier = validerPresences(id, input);
        ateliers.flush();
        return view(atelier);
    }

    Atelier validerPresences(UUID id, Presences input) {
        Atelier atelier = lock(id);
        if (atelier.fin.isAfter(LocalDateTime.now())) throw conflict("Atelier pas encore termine");
        var bookings = reservations.findAllByAtelierId(id).stream()
                .filter(r -> r.statut == CONFIRMEE).toList();
        var confirmed = bookings.stream().map(r -> r.etudiantId).collect(Collectors.toSet());
        if (!confirmed.containsAll(input.presents())) throw bad("Un etudiant present ne dispose pas de reservation confirmee");
        if (atelier.presencesValideesLe != null) {
            var present = bookings.stream().filter(r -> r.presence == Reservation.Presence.PRESENT)
                    .map(r -> r.etudiantId).collect(Collectors.toSet());
            if (!present.equals(input.presents())) throw conflict("Presences deja validees");
            return atelier;
        }
        for (Reservation booking : bookings) {
            booking.presence = input.presents().contains(booking.etudiantId)
                    ? Reservation.Presence.PRESENT : Reservation.Presence.ABSENT;
        }
        atelier.presencesValideesLe = LocalDateTime.now();
        workshopOutbox.enqueue(atelier.id, atelier.formationRef, atelier.presencesValideesLe, input.presents());
        return atelier;
    }

    private static AtelierView view(Atelier atelier) {
        return new AtelierView(atelier.id, atelier.titre, atelier.formationRef, atelier.responsableId,
                atelier.salle, atelier.debut, atelier.fin, atelier.capacite, atelier.version,
                atelier.presencesValideesLe);
    }

    private static SalleView view(Salle salle) {
        return new SalleView(salle.id, salle.nom, salle.capacite);
    }

    private static CreneauView view(Creneau slot, Atelier atelier) {
        return new CreneauView(slot.id, atelier.id, slot.salle.getId(), atelier.debut, atelier.fin);
    }

    private static ReservationView view(Reservation booking) {
        return new ReservationView(booking.id, booking.atelier.getId(), booking.etudiantId,
                booking.statut, booking.creneau == null ? null : booking.creneau.getId(), booking.presence);
    }

    private void validateRoom(Atelier atelier) {
        var rooms = salles.lockAll();
        rooms.stream().filter(s -> s.nom.equalsIgnoreCase(atelier.salle)).findFirst().ifPresent(room -> {
            if (atelier.capacite > room.capacite) throw conflict("Capacite de la salle insuffisante");
        });
        if (ateliers.countOverlaps(atelier.id, atelier.salle, atelier.debut, atelier.fin) != 0) {
            throw conflict("Salle deja occupee sur cette plage");
        }
    }

    private void ensurePlace(Atelier a) {
        if(!a.debut.isAfter(LocalDateTime.now())) throw conflict("Reservations fermees pour cet atelier");
        if(reservations.countByAtelierIdAndStatut(a.id,CONFIRMEE)>=a.capacite) throw conflict("Atelier complet");
    }
    private void validateDates(LocalDateTime debut, LocalDateTime fin) {
        if(!debut.isAfter(LocalDateTime.now()) || !fin.isAfter(debut)) throw bad("Dates invalides: debut futur et fin apres debut requis");
    }
    private static ResponseStatusException missing(String type) { return new ResponseStatusException(HttpStatus.NOT_FOUND,type+" introuvable"); }
    private static ResponseStatusException conflict(String msg) { return new ResponseStatusException(HttpStatus.CONFLICT,msg); }
    private static ResponseStatusException bad(String msg) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,msg); }
}
