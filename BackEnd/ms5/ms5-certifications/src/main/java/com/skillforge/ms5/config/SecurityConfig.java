package com.skillforge.ms5.config;

import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
 @Bean SecurityFilterChain security(HttpSecurity http, @Value("${KEYCLOAK_CLIENT_ID:API Gateway}") String client) throws Exception {
  JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
  converter.setJwtGrantedAuthoritiesConverter(jwt -> roles(jwt, client));
  return http.csrf(c -> c.disable()).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
    .authorizeHttpRequests(a -> a
      .requestMatchers("/actuator/health","/actuator/info","/v3/api-docs/**","/swagger-ui/**","/swagger-ui.html").permitAll()
      .requestMatchers(HttpMethod.GET,"/api/v1/certificats/verifier/**").permitAll()
      .requestMatchers("/api/v1/portfolios/revision","/api/v1/portfolios/revision/**").hasAnyRole("CERTIFIER","ADMIN")
      .requestMatchers(HttpMethod.POST,"/api/v1/certificats/emission","/api/v1/certificats/regles").hasAnyRole("CERTIFIER","ADMIN")
      .requestMatchers(HttpMethod.PATCH,"/api/v1/certificats/*/revocation").hasAnyRole("CERTIFIER","ADMIN")
      .anyRequest().authenticated())
    .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter))).build();
 }
 private Collection<GrantedAuthority> roles(Jwt jwt,String client) {
  Set<GrantedAuthority> result = new HashSet<>();
  add(result,jwt.getClaim("realm_access"));
  Object resources=jwt.getClaim("resource_access");
  if(resources instanceof Map<?,?> m) add(result,m.get(client));
  return result;
 }
 private void add(Set<GrantedAuthority> result,Object container){
  if(container instanceof Map<?,?> m && m.get("roles") instanceof Collection<?> rs)
   for(Object role:rs) if(role instanceof String r) result.add(new SimpleGrantedAuthority("ROLE_"+r));
 }
}
