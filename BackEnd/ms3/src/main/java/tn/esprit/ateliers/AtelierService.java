package tn.esprit.ateliers;

import static tn.esprit.ateliers.ApiModels.*;
import static tn.esprit.ateliers.Reservation.Statut.CONFIRMEE;
import java.time.LocalDateTime;
import java.util.UUID;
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
    public AtelierService(AtelierRepository ateliers, ReservationRepository reservations, FormationVerifier formations) {
        this.ateliers = ateliers; this.reservations = reservations; this.formations = formations;
    }
    @Transactional(readOnly=true)
    public Page<Atelier> list(Pageable pageable) { return ateliers.findAll(pageable); }
    @Transactional(readOnly=true)
    public Atelier get(UUID id) { return ateliers.findById(id).orElseThrow(() -> missing("Atelier")); }
    private Atelier lock(UUID id) { return ateliers.lockById(id).orElseThrow(() -> missing("Atelier")); }
    public Atelier create(AtelierInput input) {
        validateDates(input.debut(), input.fin());
        formations.verify(input.formationRef());
        Atelier a = new Atelier();
        a.titre=input.titre().trim(); a.formationRef=input.formationRef(); a.responsableId=input.responsableId();
        a.salle=input.salle().trim(); a.debut=input.debut(); a.fin=input.fin(); a.capacite=input.capacite();
        return ateliers.save(a);
    }
    public Atelier update(UUID id, AtelierPatch p) {
        Atelier a=lock(id);
        if (!a.debut.isAfter(LocalDateTime.now())) throw conflict("Atelier deja commence");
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
        return a;
    }
    public void delete(UUID id) {
        Atelier a=lock(id);
        if (reservations.existsByAtelierId(id)) throw conflict("Supprimer les reservations avant l'atelier");
        ateliers.delete(a);
    }
    @Transactional(readOnly=true)
    public Page<ReservationView> reservations(Pageable p) { return reservations.findAll(p).map(ReservationView::from); }
    @Transactional(readOnly=true)
    public ReservationView reservation(UUID id) { return ReservationView.from(findReservation(id)); }
    private Reservation findReservation(UUID id) { return reservations.findById(id).orElseThrow(() -> missing("Reservation")); }
    public ReservationView reserve(ReservationInput input) {
        Atelier a=lock(input.atelierId());
        if(reservations.existsByAtelierIdAndEtudiantId(a.id,input.etudiantId())) throw conflict("Reservation existante; modifier son statut pour la reactiver");
        ensurePlace(a);
        Reservation r=new Reservation(); r.atelier=a; r.etudiantId=input.etudiantId(); r.statut=CONFIRMEE;
        return ReservationView.from(reservations.save(r));
    }
    public ReservationView updateReservation(UUID id, ReservationPatch p) {
        Reservation r=findReservation(id);
        Atelier a=lock(r.atelier.getId());
        if(r.statut!=p.statut() && p.statut()==CONFIRMEE) ensurePlace(a);
        r.statut=p.statut();
        return ReservationView.from(r);
    }
    public void deleteReservation(UUID id) {
        Reservation r=findReservation(id); lock(r.atelier.getId()); reservations.delete(r);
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

