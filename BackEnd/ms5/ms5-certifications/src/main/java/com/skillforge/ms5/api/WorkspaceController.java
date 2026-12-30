package com.skillforge.ms5.api;

import com.skillforge.ms5.api.ApiDtos.*;
import com.skillforge.ms5.domain.*;
import com.skillforge.ms5.repository.*;
import com.skillforge.ms5.service.Ms5Service;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1/portfolios")
public class WorkspaceController {
 private final Ms5Service service;
 private final PortfolioRepository portfolios;
 private final AssessmentSnapshotRepository assessments;
 private final ChallengeCompletionRepository challenges;
 private final WorkshopCompletionRepository workshops;
 public WorkspaceController(Ms5Service service,PortfolioRepository portfolios,AssessmentSnapshotRepository assessments,ChallengeCompletionRepository challenges,WorkshopCompletionRepository workshops){
  this.service=service;this.portfolios=portfolios;this.assessments=assessments;this.challenges=challenges;this.workshops=workshops;
 }
 public record Activity(List<UUID> resultatsValides,long defisTermines,long ateliersTermines){}
 public record Project(RealisationView realisation,List<PreuveView> preuves){}
 public record Dossier(PortfolioView portfolio,List<Project> realisations,List<CertificatView> certificats,Activity acquis){}
 public record Workspace(List<Dossier> dossiers,Activity acquis){}
 private Activity activity(UUID user){
  return new Activity(assessments.findResultIds(user), challenges.countDistinctParticipations(user.toString()),workshops.countForParticipant(user));
 }
 private Dossier dossier(PortfolioView p, List<RealisationView> realisations,List<CertificatView> certs,Activity activity){
  return new Dossier(p,realisations.stream().filter(r->r.portfolioId().equals(p.id())).map(r->new Project(r,service.listProofs(r.id(),p.userId()))).toList(),certs.stream().filter(c->c.portfolioId().equals(p.id())).toList(),activity);
 }
 @GetMapping("/espace") @Transactional(readOnly=true)
 public Workspace mine(){
  UUID user=service.currentUser(null); Activity a=activity(user);
  var rs=service.listRealisations(user);var cs=service.listCertificates(user);
  return new Workspace(service.listPortfolios(user).stream().map(p->dossier(p,rs,cs,a)).toList(),a);
 }
 @GetMapping("/revision") @Transactional(readOnly=true)
 public List<Dossier> review(){
  return portfolios.findAllByPublieTrueAndVisibilite(Types.Visibilite.PUBLIQUE).stream().map(p->{
   UUID user=p.getUserId();return dossier(service.getPortfolio(p.getId(),user),service.listRealisations(user).stream().filter(r->!r.brouillon()).toList(),service.listCertificates(user),activity(user));
  }).toList();
 }
 @PostMapping("/revision/eligibilite")
 public EligibiliteView reviewEligibility(@Valid @RequestBody EligibiliteRequest req){
  return service.eligibility(service.reviewOwner(req.portfolioId()),req);
 }
}
