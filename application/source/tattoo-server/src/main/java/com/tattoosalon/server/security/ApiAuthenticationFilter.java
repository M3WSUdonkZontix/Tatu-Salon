package com.tattoosalon.server.security;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

@Component
public class ApiAuthenticationFilter extends OncePerRequestFilter {
    private final AuthService auth;
    private final ObjectMapper json;

    public ApiAuthenticationFilter(AuthService auth, ObjectMapper json) {
        this.auth = auth;
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String p = request.getRequestURI();
        return !p.startsWith("/api/")
                || p.equals("/api/health")
                || p.equals("/api/auth/login")
                || p.equals("/api/auth/register")
                || p.startsWith("/api/map/")
                || p.equals("/api/public/salons");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        SessionUser user;
        try {
            user =
                    header != null && header.startsWith("Bearer ")
                            ? auth.authenticate(header.substring(7))
                            : null;
        } catch (DataAccessException ex) {
            reject(res, 503, "База данных временно недоступна");
            return;
        }
        if (user == null) {
            reject(res, 401, "Требуется вход в систему");
            return;
        }
        req.setAttribute("user", user);
        chain.doFilter(req, res);
    }

    private void reject(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        json.writeValue(res.getWriter(), Map.of("message", message));
    }
}
