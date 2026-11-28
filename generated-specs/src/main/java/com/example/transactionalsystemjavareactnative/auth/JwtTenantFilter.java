package com.example.transactionalsystemjavareactnative.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates /api requests with an HS256 bearer token (JWT_SECRET) and exposes, as request attributes, the
 * tenant from the "tenant_id" claim ("tenantId") and the caller's subject, roles and permissions ("caller").
 * The tenant is never read from a header such as X-Tenant-Id, and there is no default tenant for a request
 * that sends a token: without a valid one it gets 401. A GET without any token goes on as nobody in
 * GHK_DEFAULT_TENANT ("anonymous"), and each controller answers 401 unless its feature reads in public.
 */
@Component
@Order(1)
public class JwtTenantFilter extends OncePerRequestFilter {
    public static final String TENANT_CLAIM = "tenant_id";
    public static final String TENANT_ATTRIBUTE = "tenantId";
    public static final String CALLER_ATTRIBUTE = "caller";
    public static final String ANONYMOUS_ATTRIBUTE = "anonymous";
    private static final ObjectMapper JSON = new ObjectMapper();
    private final String secret;

    public JwtTenantFilter(@Value("${ghk.jwt-secret:}") String secret) {
        this.secret = secret;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // The sign-in and the registration are what issue tokens.
        return !path.startsWith("/api/") || path.matches("/api/v1/auth/(login|register)");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        Map<?, ?> claims = claimsOf(request.getHeader("Authorization"), secret);
        String tenant = claims != null && claims.get(TENANT_CLAIM) instanceof String t && !t.isBlank() ? t : null;
        if (tenant == null && "GET".equals(request.getMethod()) && request.getHeader("Authorization") == null) {
            String fallback = System.getenv("GHK_DEFAULT_TENANT");
            request.setAttribute(TENANT_ATTRIBUTE, fallback == null || fallback.isBlank() ? "default" : fallback);
            request.setAttribute(CALLER_ATTRIBUTE, new com.example.transactionalsystemjavareactnative.runtime.Contracts.Caller(null, java.util.List.of(), java.util.List.of()));
            request.setAttribute(ANONYMOUS_ATTRIBUTE, Boolean.TRUE);
            chain.doFilter(request, response);
            return;
        }
        if (tenant == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(com.example.transactionalsystemjavareactnative.api.Problems.contentType());
            response.getWriter().write(com.example.transactionalsystemjavareactnative.api.Problems.json(401, "A valid bearer token with a tenant is required", "UNAUTHENTICATED", request.getRequestURI(), request.getHeader("traceparent"), null));
            return;
        }
        java.util.List<String> permissions = new java.util.ArrayList<>(strings(claims.get("permissions")));
        permissions.addAll(strings(claims.get("scope")));
        request.setAttribute(TENANT_ATTRIBUTE, tenant);
        request.setAttribute(CALLER_ATTRIBUTE, new com.example.transactionalsystemjavareactnative.runtime.Contracts.Caller(claims.get("sub") instanceof String sub ? sub : null, strings(claims.get("roles")), permissions));
        request.setAttribute(ANONYMOUS_ATTRIBUTE, Boolean.FALSE);
        chain.doFilter(request, response);
    }

    private static java.util.List<String> strings(Object v) {
        if (v instanceof java.util.List<?> l) return l.stream().map(String::valueOf).toList();
        if (v instanceof String s && !s.isBlank()) return java.util.Arrays.stream(s.split("[ ,]+")).filter(x -> !x.isEmpty()).toList();
        return java.util.List.of();
    }

    /** Tenant claim of a valid HS256 token (signature, exp, nbf checked), else null. */
    public static String tenantOf(String authorization, String secret) {
        Map<?, ?> claims = claimsOf(authorization, secret);
        return claims != null && claims.get(TENANT_CLAIM) instanceof String t && !t.isBlank() ? t : null;
    }

    /** Claims of a valid HS256 token (signature, exp, nbf checked), else null. */
    public static Map<?, ?> claimsOf(String authorization, String secret) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7) || secret == null || secret.isEmpty()) return null;
        String[] parts = authorization.substring(7).trim().split("\\.");
        if (parts.length != 3) return null;
        try {
            Map<?, ?> header = JSON.readValue(Base64.getUrlDecoder().decode(parts[0]), Map.class);
            if (!"HS256".equals(header.get("alg"))) return null;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal((parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8));
            if (!MessageDigest.isEqual(expected, Base64.getUrlDecoder().decode(parts[2]))) return null;
            Map<?, ?> claims = JSON.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            long now = System.currentTimeMillis() / 1000;
            if (claims.get("exp") instanceof Number exp && now >= exp.longValue()) return null;
            if (claims.get("nbf") instanceof Number nbf && now < nbf.longValue()) return null;
            return claims;
        } catch (Exception e) {
            return null;
        }
    }

    /** Signs an HS256 token (tests and local tooling; production tokens come from your identity provider). */
    public static String sign(Map<String, Object> claims, String secret) throws Exception {
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        String head = enc.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String body = enc.encodeToString(JSON.writeValueAsBytes(claims));
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return head + "." + body + "." + enc.encodeToString(mac.doFinal((head + "." + body).getBytes(StandardCharsets.UTF_8)));
    }
}
