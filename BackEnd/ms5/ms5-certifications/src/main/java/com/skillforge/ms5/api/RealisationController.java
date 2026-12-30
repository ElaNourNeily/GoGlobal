package com.skillforge.ms5.api;
import com.skillforge.ms5.api.ApiDtos.*;import com.skillforge.ms5.service.Ms5Service;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/realisations")
public class RealisationController{
 private final Ms5Service service;public RealisationController(Ms5Service s){service=s;}private UUID user(String h){return service.currentUser(h);}
 @PostMapping public ResponseEntity<RealisationView> create(@Valid @RequestBody RealisationRequest b,@RequestHeader(name="X-User-Id",required=false)String h){return ResponseEntity.status(201).body(service.createRealisation(user(h),b));}
 @GetMapping public List<RealisationView> list(@RequestHeader(name="X-User-Id",required=false)String h){return service.listRealisations(user(h));}
 @GetMapping("/{id}") public RealisationView get(@PathVariable UUID id,@RequestHeader(name="X-User-Id",required=false)String h){return service.getRealisation(id,user(h));}
 @PatchMapping("/{id}") public RealisationView patch(@PathVariable UUID id,@Valid @RequestBody RealisationPatch b,@RequestHeader(name="X-User-Id",required=false)String h){return service.patchRealisation(id,user(h),b);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id,@RequestHeader(name="X-User-Id",required=false)String h){service.deleteRealisation(id,user(h));return ResponseEntity.noContent().build();}
 @PostMapping("/{id}/publication") public RealisationView publish(@PathVariable UUID id,@RequestHeader(name="X-User-Id",required=false)String h){return service.publishRealisation(id,user(h));}
}
