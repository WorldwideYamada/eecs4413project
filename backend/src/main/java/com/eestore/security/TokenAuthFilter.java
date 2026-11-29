package com.eestore.security;

import com.eestore.dao.UserDao;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class TokenAuthFilter extends OncePerRequestFilter {

    private final TokenStore tokenStore;
    private final UserDao userDao;

    public TokenAuthFilter(TokenStore tokenStore, UserDao userDao) {
        this.tokenStore = tokenStore;
        this.userDao = userDao;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            tokenStore
                    .resolve(token)
                    .flatMap(userDao::findById)
                    .ifPresent(
                            user -> {
                                AuthUser principal = new AuthUser(user);
                                var auth =
                                        new UsernamePasswordAuthenticationToken(
                                                principal, null, principal.getAuthorities());
                                SecurityContextHolder.getContext().setAuthentication(auth);
                            });
        }
        filterChain.doFilter(request, response);
    }
}
