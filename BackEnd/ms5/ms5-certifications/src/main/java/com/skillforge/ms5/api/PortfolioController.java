package com.skillforge.ms5.api;
import com.skillforge.ms5.api.ApiDtos.*;import com.skillforge.ms5.service.Ms5Service;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.security.core.Authentication;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/portfolios")
public class PortfolioController{
 private final Ms5Service service;public PortfolioController(Ms5Service s){service=s;}private UUID user(Authentication a,String h){return service.currentUser(a,h);}
 @PostMapping public ResponseEntity<PortfolioView> create(@Valid @RequestBody PortfolioRequest b,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return ResponseEntity.status(201).body(service.createPortfolio(user(a,h),b));}
 @GetMapping public List<PortfolioView> list(Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.listPortfolios(user(a,h));}
 @GetMapping("/{id}") public PortfolioView get(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.getPortfolio(id,user(a,h));}
 @PatchMapping("/{id}") public PortfolioView patch(@PathVariable UUID id,@Valid @RequestBody PortfolioPatch b,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.patchPortfolio(id,user(a,h),b);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){service.deletePortfolio(id,user(a,h));return ResponseEntity.noContent().build();}
 @PostMapping("/{id}/publication") public PortfolioView publish(@PathVariable UUID id,Authentication a,@RequestHeader(name="X-User-Id",required=false)String h){return service.publishPortfolio(id,user(a,h));}
}
