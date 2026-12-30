package com.skillforge.ms5.api;
import com.skillforge.ms5.api.ApiDtos.*;import com.skillforge.ms5.domain.RegleCertification;import com.skillforge.ms5.service.Ms5Service;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/certificats")
public class CertificatController{
 private final Ms5Service service;public CertificatController(Ms5Service s){service=s;}private UUID user(String h){return service.currentUser(h);}
 @PostMapping("/eligibilite") public EligibiliteView eligibility(@Valid @RequestBody EligibiliteRequest b,@RequestHeader(name="X-User-Id",required=false)String h){return service.eligibility(user(h),b);}
 @PostMapping("/emission") public ResponseEntity<CertificatView> issue(@Valid @RequestBody EmissionRequest b,@RequestHeader(name="X-User-Id",required=false)String h){return ResponseEntity.status(201).body(service.issue(service.reviewOwner(b.portfolioId()),b));}
 @GetMapping public List<CertificatView> list(@RequestHeader(name="X-User-Id",required=false)String h){return service.listCertificates(user(h));}
 @GetMapping("/verifier/{code}") public VerificationPublique verify(@PathVariable String code){return service.verify(code);}
 @PatchMapping("/{id}/revocation") public CertificatView revoke(@PathVariable UUID id,@Valid @RequestBody RevocationRequest b,@RequestHeader(name="X-User-Id",required=false)String h){return service.revokeByCertifier(id,b.motif());}
 @GetMapping("/regles") public List<RuleView> rules(){return service.listRules();}
 @PostMapping("/regles") public ResponseEntity<Map<String,Object>> addRule(@Valid @RequestBody RegleRequest b){RegleCertification r=service.addRule(b.typeCertification(),b.preuvesRequises(),b.evaluationsRequises(),b.description());return ResponseEntity.status(201).body(Map.of("id",r.getId(),"typeCertification",r.getTypeCertification(),"version",r.getVersion(),"preuvesRequises",r.getPreuvesRequises(),"evaluationsRequises",r.getEvaluationsRequises(),"description",r.getDescription()));}
}
