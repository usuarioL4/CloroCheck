package com.clorocheck.medicion.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Si llega "Authorization: Bearer <token>" válido, autentica la petición. */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            jwtService.validar(header.substring(7).trim()).ifPresent(claims -> {
                if (claims.get("uid") instanceof Number uid) {
                    String rolClaim = claims.get("rol", String.class);
                    String autoridad;
                    try {
                        autoridad = "ROLE_" + (rolClaim == null ? "OPERADOR" :
                                com.clorocheck.medicion.security.RolToken.validar(rolClaim));
                    } catch (IllegalArgumentException ex) {
                        return;
                    }
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(
                                    uid.longValue(), null, List.of(new SimpleGrantedAuthority(autoridad))));
                }
            });
        }
        chain.doFilter(req, res);
    }
}
