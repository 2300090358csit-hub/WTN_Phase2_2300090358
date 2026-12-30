package com.rentwheels.booking.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    public record UserPrincipal(Long userId, String email, String role, String fullName) implements Principal {
        @Override public String getName() { return email; }
        public boolean isAdmin() { return "ADMIN".equals(role); }
        public boolean isStaffOrAdmin() { return "STAFF".equals(role) || "ADMIN".equals(role); }
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, @Value("${app.jwt.secret}") String secret) throws Exception {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        OncePerRequestFilter jwtFilter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                String hdr = req.getHeader(HttpHeaders.AUTHORIZATION);
                if (hdr != null && hdr.startsWith("Bearer ")) {
                    try {
                        Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(hdr.substring(7)).getPayload();
                        UserPrincipal p = new UserPrincipal(
                                Long.parseLong(c.getSubject()),
                                c.get("email", String.class),
                                c.get("role", String.class),
                                c.get("fullName", String.class));
                        var auth = new UsernamePasswordAuthenticationToken(p, null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + p.role())));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    } catch (JwtException | IllegalArgumentException ex) {
                        SecurityContextHolder.clearContext();
                    }
                }
                chain.doFilter(req, res);
            }
        };

        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/pricing/estimate").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/bookings/available-vehicles", "/api/coupons/validate/**").permitAll()
                        .requestMatchers("/actuator/health", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
