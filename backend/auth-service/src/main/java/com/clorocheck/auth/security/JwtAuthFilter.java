package com.clorocheck.auth.security;

import com.clorocheck.auth.model.Rol;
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
                String rolClaim = claims.get("rol", String.class);
                String autoridad;
                try {
                    autoridad = "ROLE_" + (rolClaim == null ? Rol.OPERADOR.name() : Rol.valueOf(rolClaim).name());
                } catch (IllegalArgumentException ex) {
                    return; // A signed token with an unknown role is not trusted.
                }
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                claims.getSubject(), null, List.of(new SimpleGrantedAuthority(autoridad))));
            });
        }
        chain.doFilter(req, res);
    }
}
