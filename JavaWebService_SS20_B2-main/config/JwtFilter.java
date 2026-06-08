package com.example.demo.config;

import com.example.demo.model.TokenSession;
import com.example.demo.repository.TokenSessionRepository;
import com.example.demo.service.GalleryService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class JwtFilter extends OncePerRequestFilter {

    @Autowired
    private GalleryService galleryService;

    @Autowired
    private TokenSessionRepository tokenSessionRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String jwt = authHeader.substring(7);

            if (galleryService.validateJwtStructure(jwt)) {


                String username = galleryService.getUsernameFromToken(jwt);

                boolean hasActiveSession = false;
                var accountOpt = tokenSessionRepository.findByRefreshTokenValue(jwt);

                List<TokenSession> sessions = tokenSessionRepository.findAll();

                boolean isTokenValidInDb = sessions.stream()
                        .anyMatch(s -> s.getAccount().getUsername().equals(username) && !s.isRevoked());

                if (isTokenValidInDb) {
                    String rolesString = galleryService.getRolesFromToken(jwt);

                    if (username != null && rolesString != null) {
                        List<SimpleGrantedAuthority> authorities = Arrays.stream(rolesString.split(","))
                                .map(SimpleGrantedAuthority::new)
                                .collect(Collectors.toList());

                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(username, null, authorities);
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                } else {
                    SecurityContextHolder.clearContext();
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}