// REMARK: Keep this exact package so Spring Boot can find and register your controller
package com.example.lab8.controller; // This package places the controller under com.example.lab8 so Spring Boot can scan it automatically.

import org.springframework.http.MediaType;       // For Content-Type constants
import org.springframework.http.ResponseEntity; // For returning proper HTTP responses
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;

// Marks this class as a REST API controller (returns JSON or plain text directly).
@RestController
public class ApiControllerStatus {

    // Track when the server started for uptime calculation
    private static final long START_NANOS = System.nanoTime();

    // Helper method to compute uptime in seconds
    private static double getUptimeSeconds() {
        return (System.nanoTime() - START_NANOS) / 1_000_000_000.0;
    }

    // 1. Simple GET endpoint
    @GetMapping("/hello")
    public String sayHello() {
        return "Hello from Spring Boot REST Server!";
    }

    // 2. Dynamic GET endpoint showing current time
    @GetMapping("/time")
    public Map<String, String> getTime() {
        Map<String, String> response = new HashMap<>();
        response.put("serverTime", LocalDateTime.now().toString());
        return response;
    }

    // 3. POST endpoint for chat messages (JSON version)
    // @PostMapping("/chat")
    // public Map<String, String> chat(@RequestBody Map<String, String> message) {
    //     String userMessage = message.get("message");
    //     Map<String, String> reply = new HashMap<>();
    //     reply.put("userMessage", userMessage);
    //     reply.put("serverReply", "You said: " + userMessage);
    //     return reply;
    // }

    // NEW: safer version of the same /chat endpoint
    @PostMapping(value = "/chat", consumes = "application/json", produces = "application/json")
    public ResponseEntity<Map<String, String>> chat(@RequestBody(required = false) Map<String, String> message) {
        if (message == null || !message.containsKey("message")) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Bad Request");
            err.put("hint", "Send JSON body like: {\"message\":\"Hi server!\"} with Content-Type: application/json");
            return ResponseEntity.badRequest().body(err);
        }
        String userMessage = message.get("message");
        Map<String, String> reply = new HashMap<>();
        reply.put("userMessage", userMessage);
        reply.put("serverReply", "You said: " + userMessage);
        return ResponseEntity.ok(reply);
    }

    // ============================================================
    // NEW CODE BELOW (added separately, your original lines unchanged)
    // ============================================================

    // FIX: change path to avoid duplicate mapping with /chat
    @PostMapping(
        value = "/chat-safe", // FIX: was "/chat"
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, String> chatSafe(@RequestBody(required = false) Map<String, String> message) {
        if (message == null || !message.containsKey("message")) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Bad Request");
            error.put("hint", "Send JSON body like: {\"message\":\"Hello\"}");
            return error;
        }
        String userMessage = message.get("message");
        Map<String, String> reply = new HashMap<>();
        reply.put("userMessage", userMessage);
        reply.put("serverReply", "You said: " + userMessage);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // NEW: Accept plain text instead of JSON
    @PostMapping(value = "/chat-text", consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> chatText(@RequestBody String message) {
        Map<String, String> reply = new HashMap<>();
        reply.put("userMessage", message);
        reply.put("serverReply", "You said (plain text): " + message);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // NEW: Accept form data (x-www-form-urlencoded)
    @PostMapping(value = "/chat-form", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> chatForm(@RequestParam String message) {
        Map<String, String> reply = new HashMap<>();
        reply.put("userMessage", message);
        reply.put("serverReply", "You said (form): " + message);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // UPDATED: Root and /status endpoints with uptime support
    @GetMapping("/")
    public String root() {
        return "Spring Boot REST Server running on http://localhost:8080";
    }

    // /status now returns uptime and timestamp as JSON
    @GetMapping(value = "/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "OK");
        m.put("uptimeSeconds", getUptimeSeconds());
        m.put("currentTime", LocalDateTime.now().toString());
        return m;
    }
}
