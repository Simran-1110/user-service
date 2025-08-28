package com.nuclei.user.controller;

import com.nuclei.user.service.ICacheService;
import com.nuclei.user.grpc.AuthServerInterceptor;
import com.nuclei.user.grpc.AuthContext;
import com.nuclei.user.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/cache")
public class CacheManagementController {

    private static final Logger logger = LoggerFactory.getLogger(CacheManagementController.class);

    @Autowired
    private ICacheService cacheService;

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        try {
            AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
            if (auth == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Missing/invalid token"));
            }

            if (!JwtUtil.isAdminOrSuperAdminRole(auth.getRole())) {
                return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));
            }

            Map<String, Object> stats = new HashMap<>();
            stats.put("cacheSize", cacheService.getCacheSize());
            stats.put("cacheEnabled", cacheService.isCacheEnabled());
            stats.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            logger.error("Error retrieving cache stats", e);
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error"));
        }
    }

    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, Object>> clearAllCaches() {
        try {
            AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
            if (auth == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Missing/invalid token"));
            }

            if (!JwtUtil.isAdminOrSuperAdminRole(auth.getRole())) {
                return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));
            }

            cacheService.clearAllCaches();

            Map<String, Object> response = new HashMap<>();
            response.put("message", "All caches cleared successfully");
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error clearing all caches", e);
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error"));
        }
    }

    @DeleteMapping("/clear/user/{userId}")
    public ResponseEntity<Map<String, Object>> clearUserCaches(@PathVariable String userId) {
        try {
            AuthContext auth = AuthServerInterceptor.AUTH_CTX_KEY.get();
            if (auth == null) {
                return ResponseEntity.status(401).body(Map.of("error", "Missing/invalid token"));
            }

            boolean allowed = JwtUtil.isAdminOrSuperAdminRole(auth.getRole()) || userId.equals(auth.getUserId());
            if (!allowed) {
                return ResponseEntity.status(403).body(Map.of("error", "Forbidden"));
            }

            cacheService.invalidateAllCachesForUser(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Caches cleared for user: " + userId);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error clearing user caches for userId: {}", userId, e);
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error"));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getCacheHealth() {
        try {
            Map<String, Object> health = new HashMap<>();
            health.put("status", "UP");
            health.put("cacheEnabled", cacheService.isCacheEnabled());
            health.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(health);

        } catch (Exception e) {
            logger.error("Error checking cache health", e);
            Map<String, Object> health = new HashMap<>();
            health.put("status", "DOWN");
            health.put("error", e.getMessage());
            health.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(503).body(health);
        }
    }
}
