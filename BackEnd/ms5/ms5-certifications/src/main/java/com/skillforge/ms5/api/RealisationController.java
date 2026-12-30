package com.skillforge.ms5.api;
import com.skillforge.ms5.api.ApiDtos.*;import com.skillforge.ms5.service.Ms5Service;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/realisations")
public class RealisationController{
 private final Ms5Service service;public RealisationController(Ms5Service s){service=s;}private UUID user(Authentication a,String h){return service.currentUser(a,h);}
 @PostMapping public ResponseEntity<RealisationView> create(@Valid @RequestBody RealisationRequest b,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return ResponseEntity.status(201).body(service.createRealisation(user(a,h),b));}
 @GetMapping public List<RealisationView> list(Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.listRealisations(user(a,h));}
 @GetMapping("/{id}") public RealisationView get(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.getRealisation(id,user(a,h));}
 @PatchMapping("/{id}") public RealisationView patch(@PathVariable UUID id,@Valid @RequestBody RealisationPatch b,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.patchRealisation(id,user(a,h),b);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){service.deleteRealisation(id,user(a,h));return ResponseEntity.noContent().build();}
 @PostMapping("/{id}/publication") public RealisationView publish(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.publishRealisation(id,user(a,h));}
}
