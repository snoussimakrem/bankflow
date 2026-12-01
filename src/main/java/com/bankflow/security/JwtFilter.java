package com.bankflow.security;
import com.bankflow.repo.UserRepository; import jakarta.servlet.*; import jakarta.servlet.http.*; import org.springframework.web.filter.OncePerRequestFilter; import org.springframework.security.authentication.UsernamePasswordAuthenticationToken; import org.springframework.security.core.*; import org.springframework.security.core.authority.SimpleGrantedAuthority; import org.springframework.security.core.context.SecurityContextHolder; import org.springframework.stereotype.Component; import java.io.IOException; import java.util.*;
@Component public class JwtFilter extends OncePerRequestFilter {
private final JwtService jwt;private final UserRepository users;
public JwtFilter(JwtService jwt,UserRepository users){this.jwt=jwt;this.users=users;}
@Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
String header=req.getHeader("Authorization");if(header!=null&&header.startsWith("Bearer ")){try{String email=jwt.subject(header.substring(7));users.findByEmail(email).filter(u->u.enabled).ifPresent(u->{var auth=new UsernamePasswordAuthenticationToken(u.email,null,List.of(new SimpleGrantedAuthority("ROLE_"+u.role.name())));SecurityContextHolder.getContext().setAuthentication(auth);});}catch(Exception ignored){SecurityContextHolder.clearContext();}}
chain.doFilter(req,res);
}}
