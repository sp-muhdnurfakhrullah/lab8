// Keep this exact package so Spring Boot finds your controller:
package com.example.lab8.controller; // This package places the controller under com.example.lab8 so Spring Boot can scan it automatically.

import org.springframework.beans.factory.annotation.Value;      // read env/config (API key)
import org.springframework.http.MediaType;                    // Content-Type constants
import org.springframework.http.ResponseEntity;               // HTTP responses
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * REST controller with:
 *  - GET  /hello            : simple greeting
 *  - GET  /time             : server time (JSON)
 *  - POST /chat             : JSON echo (AUTH + stores history)
 *  - POST /chat-safe        : JSON echo (no auth, helpful for demo)
 *  - POST /chat-text        : text/plain -> JSON echo
 *  - POST /chat-form        : x-www-form-urlencoded -> JSON echo
 *  - GET  /                 : root text (browser friendly)
 *  - GET  /status           : JSON with uptime + timestamp
 *  - GET  /chat/history     : returns last N messages (AUTH)
 *
 * NOTE: Make sure you don't have another controller reusing these same paths,
 * or Spring will throw "Ambiguous mapping".
 */
@RestController
public class ApiController {

    // ========= UPTIME =========
    private static final long START_NANOS = System.nanoTime();
    private static double getUptimeSeconds() {
        return (System.nanoTime() - START_NANOS) / 1_000_000_000.0;
    }

    // ========= SIMPLE AUTH (API KEY from env/config) =========
    // Reads from application.properties (app.apiKey) or env APP_APIKEY; defaults to "secret123".
    @Value("${app.apiKey:secret123}")
    private String demoApiKey;

    private void requireApiKey(String apiKey) {
        if (!Objects.equals(demoApiKey, apiKey)) {
            // Simple lab-grade handling; for 401 you can add @ControllerAdvice later
            throw new RuntimeException("Unauthorized: missing or invalid API key. Add header X-API-Key.");
        }
    }

    // ========= IN-MEMORY CHAT HISTORY =========
    private static final int MAX_HISTORY = 50;
    private static final Deque<String> CHAT_HISTORY = new ArrayDeque<>();

    // -------- Endpoints --------

    // 1) Simple text hello
    @GetMapping("/hello")
    public String sayHello() {
        return "Hello from Spring Boot REST Server!";
    }

    // 2) Current time as JSON
    @GetMapping("/time")
    public Map<String, String> getTime() {
        Map<String, String> response = new HashMap<>();
        response.put("serverTime", LocalDateTime.now().toString());
        return response;
    }

    // (original simple JSON version kept here but commented)
    // @PostMapping("/chat")
    // public Map<String, String> chat(@RequestBody Map<String, String> message) { ... }

    // 3) Safer /chat with validation + AUTH + history store
    @PostMapping(value = "/chat", consumes = "application/json", produces = "application/json")
    public ResponseEntity<Map<String, String>> chat(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey,
            @RequestBody(required = false) Map<String, String> message) {

        requireApiKey(apiKey); // 🔐 protect /chat

        if (message == null || !message.containsKey("message")) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Bad Request");
            err.put("hint", "Send JSON body like: {\"message\":\"Hi server!\"} with Content-Type: application/json");
            return ResponseEntity.badRequest().body(err);
        }

        String userMessage = message.get("message");

        // Save to bounded history
        if (CHAT_HISTORY.size() >= MAX_HISTORY) CHAT_HISTORY.removeFirst();
        CHAT_HISTORY.addLast(userMessage);

        Map<String, String> reply = new LinkedHashMap<>();
        reply.put("userMessage", userMessage);
        reply.put("serverReply", "You said: " + userMessage);
        reply.put("timestamp", LocalDateTime.now().toString());
        return ResponseEntity.ok(reply);
    }

    // Accept JSON (no auth) — handy for quick demo/testing
    @PostMapping(
        value = "/chat-safe",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, String> chatSafe(@RequestBody(required = false) Map<String, String> message) {
        if (message == null || !message.containsKey("message")) {
            Map<String, String> error = new LinkedHashMap<>();
            error.put("error", "Bad Request");
            error.put("hint", "Send JSON body like: {\"message\":\"Hello\"}");
            return error;
        }
        String userMessage = message.get("message");
        Map<String, String> reply = new LinkedHashMap<>();
        reply.put("userMessage", userMessage);
        reply.put("serverReply", "You said: " + userMessage);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // Accept plain text -> JSON
    @PostMapping(value = "/chat-text", consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> chatText(@RequestBody String message) {
        Map<String, String> reply = new LinkedHashMap<>();
        reply.put("userMessage", message);
        reply.put("serverReply", "You said (plain text): " + message);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // Accept x-www-form-urlencoded -> JSON
    @PostMapping(value = "/chat-form", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> chatForm(@RequestParam String message) {
        Map<String, String> reply = new LinkedHashMap<>();
        reply.put("userMessage", message);
        reply.put("serverReply", "You said (form): " + message);
        reply.put("timestamp", LocalDateTime.now().toString());
        return reply;
    }

    // Root text (browser friendly)
    @GetMapping("/")
    public String root() {
        return "Spring Boot REST Server running on http://localhost:8080";
    }

    // JSON status with uptime
    @GetMapping(value = "/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "OK");
        m.put("uptimeSeconds", getUptimeSeconds());
        m.put("currentTime", LocalDateTime.now().toString());
        return m;
    }

    // Chat history (AUTH)
    @GetMapping(value = "/chat/history", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> chatHistory(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey) {

        requireApiKey(apiKey); // 🔐 protect /chat/history

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("count", CHAT_HISTORY.size());
        out.put("messages", new ArrayList<>(CHAT_HISTORY)); // copy to preserve order
        return out;
    }
}
