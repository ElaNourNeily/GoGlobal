package com.skillforge.ms5.api;
import com.skillforge.ms5.api.ApiDtos.*;import com.skillforge.ms5.service.Ms5Service;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/portfolios")
public class PortfolioController{
 private final Ms5Service service;public PortfolioController(Ms5Service s){service=s;}private UUID user(String h){return service.currentUser(h);}
 @PostMapping public ResponseEntity<PortfolioView> create(@Valid @RequestBody PortfolioRequest b,@RequestHeader(name="X-User-Id",required=false)String h){return ResponseEntity.status(201).body(service.createPortfolio(user(h),b));}
 @GetMapping public List<PortfolioView> list(@RequestHeader(name="X-User-Id",required=false)String h){return service.listPortfolios(user(h));}
 @GetMapping("/{id}") public PortfolioView get(@PathVariable UUID id,@RequestHeader(name="X-User-Id",required=false)String h){return service.getPortfolio(id,user(h));}
 @PatchMapping("/{id}") public PortfolioView patch(@PathVariable UUID id,@Valid @RequestBody PortfolioPatch b,@RequestHeader(name="X-User-Id",required=false)String h){return service.patchPortfolio(id,user(h),b);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id,@RequestHeader(name="X-User-Id",required=false)String h){service.deletePortfolio(id,user(h));return ResponseEntity.noContent().build();}
 @PostMapping("/{id}/publication") public PortfolioView publish(@PathVariable UUID id,@RequestHeader(name="X-User-Id",required=false)String h){return service.publishPortfolio(id,user(h));}
}
