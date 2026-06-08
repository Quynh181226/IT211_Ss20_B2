package com.example.demo.service;

import com.example.demo.dto.ArtworkDTO;
import com.example.demo.dto.AuthRequest;
import com.example.demo.dto.AuthResponse;
import com.example.demo.model.Account;
import com.example.demo.model.Artwork;
import com.example.demo.model.Role;
import com.example.demo.model.TokenSession;
import com.example.demo.repository.AccountRepository;
import com.example.demo.repository.ArtworkRepository;
import com.example.demo.repository.RoleRepository;
import com.example.demo.repository.TokenSessionRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.Key;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class GalleryService {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TokenSessionRepository tokenSessionRepository;

    @Autowired
    private ArtworkRepository artworkRepository;

    @Autowired
    private RoleRepository roleRepository;

    private final Key key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final long accessTokenExpire = 15 * 60 * 1000; // 15 phút
    private final long refreshTokenExpire = 7 * 24 * 60 * 60 * 1000; // 7 ngày

    @Transactional
    public AuthResponse login(AuthRequest request) {
        Account account = accountRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("Tai khoan khong ton tai"));

        if (!account.isActive()) {
            throw new RuntimeException("Tai khoan hien dang bi khoa");
        }

        if (!passwordEncoder.matches(request.getPassword(), account.getPassword())) {
            throw new RuntimeException("Mat khau khong chinh xac");
        }

        String roles = account.getRoles().stream()
                .map(Role::getRoleName)
                .collect(Collectors.joining(","));

        String accessToken = Jwts.builder()
                .setSubject(account.getUsername())
                .claim("roles", roles)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenExpire))
                .signWith(key)
                .compact();

        String refreshToken = Jwts.builder()
                .setSubject(account.getUsername())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshTokenExpire))
                .signWith(key)
                .compact();

        TokenSession session = TokenSession.builder()
                .account(account)
                .refreshTokenValue(refreshToken)
                .isRevoked(false)
                .isExpired(false)
                .build();
        tokenSessionRepository.save(session);

        return new AuthResponse(accessToken, refreshToken);
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        if (!validateJwtStructure(refreshToken)) {
            throw new RuntimeException("Ma lam moi khong dung dinh dang");
        }

        TokenSession session = tokenSessionRepository.findByRefreshTokenValue(refreshToken)
                .orElseThrow(() -> new RuntimeException("Phien lam viec khong ton tai"));

        if (session.isRevoked() || session.isExpired()) {
            throw new RuntimeException("Phien lam viec da bi thu hoi hoac het han");
        }

        Account account = session.getAccount();
        String roles = account.getRoles().stream()
                .map(Role::getRoleName)
                .collect(Collectors.joining(","));

        String newAccessToken = Jwts.builder()
                .setSubject(account.getUsername())
                .claim("roles", roles)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenExpire))
                .signWith(key)
                .compact();

        return new AuthResponse(newAccessToken, refreshToken);
    }

    @Transactional
    public void logout(String username) {
        Account account = accountRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Tai khoan khong ton tai"));

        List<TokenSession> activeSessions = tokenSessionRepository.findAllActiveSessionsByAccountId(account.getId());

        activeSessions.stream().forEach(s -> {
            s.setRevoked(true);
            s.setExpired(true);
        });

        tokenSessionRepository.saveAll(activeSessions);
    }

    public List<ArtworkDTO> getArtworksForCurrentUser() {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();

        List<String> authorities = SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .map(auth -> auth.getAuthority())
                .collect(Collectors.toList());

        List<Artwork> allArtworks = artworkRepository.findAll();

        return allArtworks.stream()
                .filter(artwork -> {
                    if (authorities.contains("ROLE_ADMIN")) {
                        return true;
                    }
                    if (authorities.contains("ROLE_ARTIST")) {
                        return artwork.isPublished() || artwork.getOwner().getUsername().equals(currentUsername);
                    }
                    return artwork.isPublished();
                })
                .map(artwork -> ArtworkDTO.builder()
                        .id(artwork.getId())
                        .title(artwork.getTitle())
                        .description(artwork.getDescription())
                        .isPublished(artwork.isPublished())
                        .ownerName(artwork.getOwner().getUsername())
                        .build())
                .collect(Collectors.toList());
    }

    public boolean validateJwtStructure(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
        return claims.getSubject();
    }

    public String getRolesFromToken(String token) {
        Claims claims = Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token).getBody();
        return claims.get("roles", String.class);
    }
}