package com.skillforge.ms5.api;
import com.skillforge.ms5.api.ApiDtos.*;import com.skillforge.ms5.service.Ms5Service;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/preuves")
public class PreuveController{
 private final Ms5Service service;public PreuveController(Ms5Service s){service=s;}private UUID user(Authentication a,String h){return service.currentUser(a,h);}
 @PostMapping public ResponseEntity<PreuveView> create(@Valid @RequestBody PreuveRequest b,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return ResponseEntity.status(201).body(service.addProof(user(a,h),b));}
 @GetMapping("/realisations/{id}") public List<PreuveView> list(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.listProofs(id,user(a,h));}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){service.deleteProof(id,user(a,h));return ResponseEntity.noContent().build();}
}
