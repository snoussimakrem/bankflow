package com.bankflow.security;
import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys; import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service; import javax.crypto.SecretKey; import java.util.*; import java.time.*;
@Service public class JwtService {
private final SecretKey key; private final long expiration;
public JwtService(@Value("${app.jwt.secret}") String secret,@Value("${app.jwt.expiration-minutes}") long expiration){byte[] bytes=Base64.getDecoder().decode(secret);if(bytes.length<32)throw new IllegalArgumentException("JWT secret must contain at least 32 bytes");this.key=Keys.hmacShaKeyFor(bytes);this.expiration=expiration;}
public String create(String email){Instant now=Instant.now();return Jwts.builder().subject(email).issuedAt(Date.from(now)).expiration(Date.from(now.plus(Duration.ofMinutes(expiration)))).signWith(key).compact();}
public String subject(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
}
