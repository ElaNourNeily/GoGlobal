package com.skillforge.ms5.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import java.util.*;
import java.util.stream.*;

@Configuration @EnableMethodSecurity
public class SecurityConfig {
  @Bean @ConditionalOnProperty(name="app.security.enabled",havingValue="false",matchIfMissing=true)
  SecurityFilterChain localSecurity(HttpSecurity http)throws Exception{return http.csrf(c->c.disable()).authorizeHttpRequests(a->a.anyRequest().permitAll()).build();}
  @Bean @ConditionalOnProperty(name="app.security.enabled",havingValue="true")
  SecurityFilterChain jwtSecurity(HttpSecurity http)throws Exception{return http.csrf(c->c.disable()).authorizeHttpRequests(a->a.requestMatchers("/actuator/health/**","/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/api/v1/certificats/verifier/**").permitAll().anyRequest().authenticated()).oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(jwtAuthenticationConverter()))).build();}
  @Bean JwtAuthenticationConverter jwtAuthenticationConverter(){var converter=new JwtAuthenticationConverter();converter.setJwtGrantedAuthoritiesConverter(jwt->{Set<String> roles=new HashSet<>();Object realm=jwt.getClaims().get("realm_access");if(realm instanceof Map<?,?> m && m.get("roles") instanceof Collection<?> c)c.forEach(r->roles.add(String.valueOf(r)));Object direct=jwt.getClaims().get("roles");if(direct instanceof Collection<?> c)c.forEach(r->roles.add(String.valueOf(r)));return roles.stream().<GrantedAuthority>map(r->new SimpleGrantedAuthority("ROLE_"+r.toUpperCase(Locale.ROOT))).toList();});return converter;}
}
