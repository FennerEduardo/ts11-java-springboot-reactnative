package com.example.transactionalsystemjavareactnative.api;

import com.example.transactionalsystemjavareactnative.auth.JwtTenantFilter;
import com.example.transactionalsystemjavareactnative.runtime.CommandService;
import com.example.transactionalsystemjavareactnative.runtime.Contracts;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** POST /api/v1/transaccion-reactiva-con-spring-web-flux-y-react-native/{id}/{command} (process_transaccion_reactiva_con_spring_web_flux_y_react_native); GET /api/v1/transaccion-reactiva-con-spring-web-flux-y-react-native[/{id}]. Errors: ContractExceptionHandlers. */
// ghk:implements TransaccionReactivaConSpringWebFluxYReactNative
@RestController
@RequestMapping("/api/v1/transaccion-reactiva-con-spring-web-flux-y-react-native")
public class TransaccionReactivaConSpringWebFluxYReactNativeController {
    private static final Map<String, HttpStatus> STATUS = Map.of("created", HttpStatus.ACCEPTED, "replayed", HttpStatus.OK, "in-progress", HttpStatus.CONFLICT, "key-reused", HttpStatus.UNPROCESSABLE_ENTITY);
    private final CommandService commands;

    public TransaccionReactivaConSpringWebFluxYReactNativeController(CommandService commands) {
        this.commands = commands;
    }

    @PostMapping("/{id}/{command}")
    public ResponseEntity<?> handle(
        @PathVariable("id") String id,
        @PathVariable("command") String command,
        @RequestBody(required = false) Map<String, Object> payload,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
        @RequestHeader(value = "traceparent", required = false) String traceparent,
        @RequestAttribute(JwtTenantFilter.TENANT_ATTRIBUTE) String tenantId,
        @RequestAttribute(JwtTenantFilter.CALLER_ATTRIBUTE) Contracts.Caller caller,
        HttpServletRequest request
    ) throws SQLException {
        CommandService.Result result = commands.handle(new CommandService.Request(tenantId, id, command, payload == null ? Map.of() : payload, idempotencyKey, traceparent, "TransaccionReactivaConSpringWebFluxYReactNative", caller));
        // RFC 9457: a request still in progress is a problem, not a command result.
        if ("in-progress".equals(result.status()) && Problems.problem()) {
            return ContractExceptionHandlers.problem(request, 409, "A request with this Idempotency-Key is still in progress", "IDEMPOTENCY_IN_PROGRESS", null);
        }
        // 3.8.0 PD-02: the same Idempotency-Key with another body.
        if ("key-reused".equals(result.status()) && Problems.problem()) {
            return ContractExceptionHandlers.problem(request, 422, "This Idempotency-Key was used with another request body", "IDEMPOTENCY_KEY_REUSED", null);
        }
        return ResponseEntity.status(STATUS.getOrDefault(result.status(), HttpStatus.OK)).body(result);
    }

    /** The tenant's Transacción Reactiva con Spring WebFlux y React Native aggregates (?field=value&page=&size=: the List queries of the feature). */
    @GetMapping
    public ResponseEntity<?> list(
        @RequestParam Map<String, String> query,
        @RequestAttribute(JwtTenantFilter.TENANT_ATTRIBUTE) String tenantId,
        @RequestAttribute(JwtTenantFilter.CALLER_ATTRIBUTE) Contracts.Caller caller,
        @RequestAttribute(JwtTenantFilter.ANONYMOUS_ATTRIBUTE) Boolean anonymous,
        HttpServletRequest request
    ) throws SQLException {
        if (anonymous) return unauthorized(request);
        Map<String, String> filters = new HashMap<>();
        query.forEach((k, v) -> { if (!k.equals("page") && !k.equals("size") && v != null && !v.isEmpty()) filters.put(k, v); });
        return ResponseEntity.ok(commands.list(tenantId, "TransaccionReactivaConSpringWebFluxYReactNative", filters, parse(query.get("page"), 1), parse(query.get("size"), 20), caller));
    }

    /** One Transacción Reactiva con Spring WebFlux y React Native (the Get query of the feature). */
    @GetMapping("/{id}")
    public ResponseEntity<?> get(
        @PathVariable("id") String id,
        @RequestAttribute(JwtTenantFilter.TENANT_ATTRIBUTE) String tenantId,
        @RequestAttribute(JwtTenantFilter.CALLER_ATTRIBUTE) Contracts.Caller caller,
        @RequestAttribute(JwtTenantFilter.ANONYMOUS_ATTRIBUTE) Boolean anonymous,
        HttpServletRequest request
    ) throws SQLException {
        if (anonymous) return unauthorized(request);
        return commands.get(tenantId, "TransaccionReactivaConSpringWebFluxYReactNative", id, caller)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ContractExceptionHandlers.problem(request, 404, "TransaccionReactivaConSpringWebFluxYReactNative " + id + " was not found", "NOT_FOUND", null));
    }

    /** A named query of the feature (3.8.0 PD-05): none. */
    @GetMapping("/queries/{name}")
    public ResponseEntity<?> query(
        @PathVariable("name") String name,
        @RequestParam Map<String, String> query,
        @RequestAttribute(JwtTenantFilter.TENANT_ATTRIBUTE) String tenantId,
        @RequestAttribute(JwtTenantFilter.CALLER_ATTRIBUTE) Contracts.Caller caller,
        @RequestAttribute(JwtTenantFilter.ANONYMOUS_ATTRIBUTE) Boolean anonymous,
        HttpServletRequest request
    ) throws SQLException {
        if (anonymous && !java.util.Set.of().contains(name)) return unauthorized(request);
        Map<String, String> filters = new HashMap<>();
        query.forEach((k, v) -> { if (!k.equals("page") && !k.equals("size") && v != null && !v.isEmpty()) filters.put(k, v); });
        return ResponseEntity.ok(commands.query(tenantId, "TransaccionReactivaConSpringWebFluxYReactNative", name, filters, parse(query.get("page"), 1), parse(query.get("size"), 20), caller));
    }

    private static ResponseEntity<?> unauthorized(HttpServletRequest request) {
        return ContractExceptionHandlers.problem(request, 401, "A valid bearer token with a tenant is required", "UNAUTHENTICATED", null);
    }

    private static int parse(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
