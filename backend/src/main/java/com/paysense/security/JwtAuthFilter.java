package com.paysense.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import com.paysense.repo.CustomerRepository;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt;private final CustomerRepository customers;
    public JwtAuthFilter(JwtService jwt,CustomerRepository customers){this.jwt=jwt;this.customers=customers;}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        String header=request.getHeader("Authorization");
        if(header!=null&&header.startsWith("Bearer ")){try{var id=jwt.subject(header.substring(7));var customer=customers.findById(id).orElse(null);if(customer!=null&&customer.isActive()){var auth=new UsernamePasswordAuthenticationToken(id.toString(),null,AuthorityUtils.createAuthorityList("ROLE_"+customer.getRole()));SecurityContextHolder.getContext().setAuthentication(auth);}}catch(JwtException|IllegalArgumentException ex){SecurityContextHolder.clearContext();}}
        chain.doFilter(request,response);
    }
}
