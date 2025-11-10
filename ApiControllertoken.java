// REMARK: Keep this exact package so Spring Boot can find and register your controller
package com.example.lab8.controller; // This package places the controller under com.example.lab8 so Spring Boot can scan it automatically.

import org.springframework.http.MediaType;       // For Content-Type constants
import org.springframework.http.ResponseEntity; // For returning proper HTTP responses
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.*;

// Marks this class as a REST API controller (returns JSON or plain text directly).
@RestController
public class ApiControllertoken {

    // ========= UPTIME SUPPORT =========
    private static final long START_NANOS = System.nanoTime();
    private static double getUptimeSeconds() {
        return (System.nanoTime() - START_NANOS) / 1_000_000_000.0;
    }

    // ========= IN-MEMORY CHAT HISTORY =========
    private static final int MAX_HISTORY = 50;                 // adjust as you like
    private static final Deque<String> CHAT_HISTORY = new ArrayDeque<>();

    // ========= SIMPLE AUTH (API KEY) =========
    // REMARK: Change this value for your demo/report; keep it out of source control in real apps.
    private static final String DEMO_API_KEY = "secret123";

    // REMARK: Throws RuntimeException -> Spring converts to 500 by default.
    // For a nicer 401/403 response, you could use @ControllerAdvice/ExceptionHandler—but lab keeps it simple.
    private void requireApiKey(String apiKey) {
        if (!DEMO_API_KEY.equals(apiKey)) {
            throw new RuntimeException("Unauthorized: missing or invalid API key. Add header X-API-Key.");
        }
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

    // 3. POST endpoint for chat messages (JSON version) — original (commented)
    // @PostMapping("/chat")
    // public Map<String, String> chat(@RequestBody Map<String, String> message) {
    //     String userMessage = message.get("message");
    //     Map<String, String> reply = new HashMap<>();
    //     reply.put("userMessage", userMessage);
    //     reply.put("serverReply", "You said: " + userMessage);
    //     return reply;
    // }

    // Safer version of /chat with validation + AUTH + history store
    @PostMapping(value = "/chat", consumes = "application/json", produces = "application/json")
    public ResponseEntity<Map<String, String>> chat(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey,  // 🔐 read API key
            @RequestBody(required = false) Map<String, String> message) {

        // 🔐 Enforce API key on /chat
        requireApiKey(apiKey);

        if (message == null || !message.containsKey("message")) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Bad Request");
            err.put("hint", "Send JSON body like: {\"message\":\"Hi server!\"} with Content-Type: application/json");
            return ResponseEntity.badRequest().body(err);
        }

        String userMessage = message.get("message");

        // 📝 Save to in-memory history (bounded)
        if (CHAT_HISTORY.size() >= MAX_HISTORY) CHAT_HISTORY.removeFirst();
        CHAT_HISTORY.addLast(userMessage);

        Map<String, String> reply = new HashMap<>();
        reply.put("userMessage", userMessage);
        reply.put("serverReply", "You said: " + userMessage);
        reply.put("timestamp", LocalDateTime.now().toString());
        return ResponseEntity.ok(reply);
    }

    // ============================================================
    // Your additional endpoints (left OPEN for easy testing)
    // ============================================================

    // Accept JSON (separate path to avoid duplicate with /chat)
    @PostMapping(
        value = "/chat-safe",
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

    // Accept plain text instead of JSON
    @PostMapping(value = "/chat-text", consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> chatText(@RequestBody String message) {
        Map<String, String> reply = new HashMap<>();
        reply.put("userMessage", message);
        reply.put("serverReply", "You said (plain text): " + message);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // Accept form data (x-www-form-urlencoded)
    @PostMapping(value = "/chat-form", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> chatForm(@RequestParam String message) {
        Map<String, String> reply = new HashMap<>();
        reply.put("userMessage", message);
        reply.put("serverReply", "You said (form): " + message);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // Root (text) and /status (JSON with uptime)
    @GetMapping("/")
    public String root() {
        return "Spring Boot REST Server running on http://localhost:8080";
    }

    @GetMapping(value = "/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "OK");
        m.put("uptimeSeconds", getUptimeSeconds());
        m.put("currentTime", LocalDateTime.now().toString());
        return m;
    }

    // ========= GET /chat/history (now PROTECTED by API key) =========
    @GetMapping(value = "/chat/history", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> chatHistory(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey) {

        // 🔐 Enforce API key on /chat/history
        requireApiKey(apiKey);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("count", CHAT_HISTORY.size());
        out.put("messages", new ArrayList<>(CHAT_HISTORY)); // copy to preserve ordering
        return out;
    }
}
