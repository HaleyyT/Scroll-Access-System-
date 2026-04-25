package web;

import auth.model.AuthResult;
import auth.repository.UserRepository;
import auth.service.AuthService;
import auth.service.AuthServiceImpl;
import bootstrap.Bootstrap;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import internal.models.Database;
import internal.models.Schema;
import internal.models.schemas.User;
import internal.query.Request;
import internal.query.Response;
import org.json.JSONArray;
import org.json.JSONObject;
import scroll.model.Scroll;
import scroll.model.ScrollId;
import scroll.service.ScrollService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Lightweight HTTP entry point for the web version of VSAS.
 * It keeps the existing Java domain logic and serves a static frontend shell.
 */
public final class WebApp {
    private static final int DEFAULT_PORT = 8080;

    private WebApp() {
    }

    public static void main(String[] args) throws IOException {
        Database.getInstance();
        seedDefaultAdmin();
        seedSampleScrolls();

        int port = resolvePort();
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        ScrollService scrollService = Bootstrap.scrollService();
        AuthService authService = new AuthServiceImpl();

        server.createContext("/api/health", exchange -> json(exchange, 200, new JSONObject()
            .put("status", "ok")
            .put("service", "vsas-web-foundation")
            .put("timestamp", Instant.now().toString())));
        server.createContext("/api/scrolls", new ScrollsHandler(scrollService));
        server.createContext("/api/auth/login", new LoginHandler(authService));
        server.createContext("/api/auth/register", new RegisterHandler(authService));
        server.createContext("/", new StaticHandler());
        server.setExecutor(null);
        server.start();

        System.out.printf("VSAS web foundation running at http://localhost:%d%n", port);
        System.out.println("Frontend shell: /");
        System.out.println("Health check: /api/health");
    }

    private static int resolvePort() {
        String value = System.getenv("PORT");
        if (value == null || value.isBlank()) {
            return DEFAULT_PORT;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return DEFAULT_PORT;
        }
    }

    private static void seedSampleScrolls() {
        try {
            ScrollService service = Bootstrap.scrollService();
            if (!service.list().isEmpty()) {
                return;
            }

            service.upload(
                "Catalogue of River Cities",
                "alice",
                "text/plain",
                """
                A field guide to river cities, trade routes, and archive holdings.
                Includes preservation notes, access tiers, and reference indices.
                """.getBytes(StandardCharsets.UTF_8)
            );
            service.upload(
                "Restoration Notes",
                "haley",
                "text/plain",
                """
                Conservation memo:
                - stabilize fibers
                - document ownership marks
                - prepare digital access surrogate
                """.getBytes(StandardCharsets.UTF_8)
            );
            service.upload(
                "Archive Access Policy",
                "admin",
                "text/plain",
                """
                Public visitors may browse catalogue records.
                Registered members may upload and manage their own digital scrolls.
                Admins retain oversight of collection governance.
                """.getBytes(StandardCharsets.UTF_8)
            );
            System.out.println("Seeded sample scrolls for the web shell.");
        } catch (Exception ignored) {
            System.out.println("Sample scroll seeding skipped.");
        }
    }

    private static void seedDefaultAdmin() {
        try {
            UserRepository userRepo = new UserRepository();
            User existingAdmin = userRepo.findByUsername("admin");
            if (existingAdmin != null) {
                return;
            }

            AuthService authService = new AuthServiceImpl();
            String adminId = userRepo.generateUserId();
            AuthResult result = authService.register(
                adminId,
                "admin",
                "admin123",
                "admin@vsas.system",
                "0400000000",
                "System Administrator",
                "admin"
            );
            if (result.isSuccess()) {
                System.out.println("Created default admin account for web mode.");
            }
        } catch (Exception ignored) {
            System.out.println("Default admin seeding skipped.");
        }
    }

    private static void json(HttpExchange exchange, int status, JSONObject body) throws IOException {
        byte[] bytes = body.toString(2).getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Headers", "Content-Type");
        headers.set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        } finally {
            exchange.close();
        }
    }

    private static void text(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentType);
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Headers", "Content-Type");
        headers.set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(body);
        } finally {
            exchange.close();
        }
    }

    private static JSONObject readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            String body = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            if (body.isBlank()) {
                return new JSONObject();
            }
            return new JSONObject(body);
        }
    }

    private static void methodNotAllowed(HttpExchange exchange, String allow) throws IOException {
        exchange.getResponseHeaders().set("Allow", allow);
        json(exchange, 405, new JSONObject().put("error", "method_not_allowed"));
    }

    private static final class LoginHandler implements HttpHandler {
        private final AuthService authService;

        private LoginHandler(AuthService authService) {
            this.authService = authService;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                json(exchange, 204, new JSONObject());
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                methodNotAllowed(exchange, "POST, OPTIONS");
                return;
            }

            JSONObject payload = readJsonBody(exchange);
            AuthResult result = authService.login(
                payload.optString("username", "").trim(),
                payload.optString("password", "")
            );

            if (!result.isSuccess()) {
                json(exchange, 401, new JSONObject()
                    .put("ok", false)
                    .put("message", result.getMessage()));
                return;
            }

            User user = result.getUser();
            json(exchange, 200, new JSONObject()
                .put("ok", true)
                .put("message", result.getMessage())
                .put("user", serializeUser(user)));
        }
    }

    private static final class RegisterHandler implements HttpHandler {
        private final AuthService authService;

        private RegisterHandler(AuthService authService) {
            this.authService = authService;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                json(exchange, 204, new JSONObject());
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                methodNotAllowed(exchange, "POST, OPTIONS");
                return;
            }

            JSONObject payload = readJsonBody(exchange);
            UserRepository userRepository = new UserRepository();
            String userId = payload.optString("userId", "").trim();
            if (userId.isEmpty()) {
                userId = userRepository.generateUserId();
            }

            AuthResult result = authService.register(
                userId,
                payload.optString("username", "").trim(),
                payload.optString("password", ""),
                payload.optString("email", "").trim(),
                payload.optString("phoneNumber", "").trim(),
                payload.optString("fullName", "").trim(),
                payload.optString("userType", "customer").trim()
            );

            if (!result.isSuccess()) {
                json(exchange, 400, new JSONObject()
                    .put("ok", false)
                    .put("message", result.getMessage()));
                return;
            }

            json(exchange, 201, new JSONObject()
                .put("ok", true)
                .put("message", result.getMessage())
                .put("user", serializeUser(result.getUser())));
        }
    }

    private static final class ScrollsHandler implements HttpHandler {
        private final ScrollService scrollService;

        private ScrollsHandler(ScrollService scrollService) {
            this.scrollService = scrollService;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                json(exchange, 204, new JSONObject());
                return;
            }

            String path = exchange.getRequestURI().getPath();
            if ("/api/scrolls".equals(path)) {
                if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                    listScrolls(exchange);
                    return;
                }
                if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    createScroll(exchange);
                    return;
                }
                methodNotAllowed(exchange, "GET, POST, OPTIONS");
                return;
            }

            String prefix = "/api/scrolls/";
            if (!path.startsWith(prefix)) {
                json(exchange, 404, new JSONObject().put("error", "not_found"));
                return;
            }

            String remainder = path.substring(prefix.length());
            String[] parts = remainder.split("/");
            if (parts.length < 2) {
                json(exchange, 404, new JSONObject().put("error", "not_found"));
                return;
            }

            ScrollId id = new ScrollId(parts[0]);
            String action = parts[1];
            if ("preview".equals(action) && "GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                previewScroll(exchange, id);
                return;
            }
            if ("download".equals(action) && "GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                downloadScroll(exchange, id);
                return;
            }

            methodNotAllowed(exchange, "GET, POST, OPTIONS");
        }

        private void listScrolls(HttpExchange exchange) throws IOException {
            List<Scroll> scrolls = scrollService.list().stream()
                .sorted(Comparator.comparing(Scroll::uploadedAt).reversed())
                .toList();

            JSONArray items = new JSONArray();
            for (Scroll scroll : scrolls) {
                items.put(serializeScroll(scroll));
            }

            json(exchange, 200, new JSONObject()
                .put("ok", true)
                .put("items", items)
                .put("count", items.length()));
        }

        private void createScroll(HttpExchange exchange) throws IOException {
            JSONObject payload = readJsonBody(exchange);
            String title = payload.optString("title", "").trim();
            String ownerId = payload.optString("ownerId", "").trim();
            String type = payload.optString("type", "text/plain").trim();
            String base64 = payload.optString("contentBase64", "");
            byte[] content = base64.isBlank() ? new byte[0] : Base64.getDecoder().decode(base64);

            try {
                ScrollId id = scrollService.upload(title, ownerId, type, content);
                Scroll saved = scrollService.download(id);
                json(exchange, 201, new JSONObject()
                    .put("ok", true)
                    .put("message", "Scroll uploaded successfully")
                    .put("scroll", serializeScroll(saved)));
            } catch (IllegalArgumentException error) {
                json(exchange, 400, new JSONObject()
                    .put("ok", false)
                    .put("message", error.getMessage()));
            }
        }

        private void previewScroll(HttpExchange exchange, ScrollId id) throws IOException {
            try {
                ScrollService.Preview preview = scrollService.preview(id, 320);
                json(exchange, 200, new JSONObject()
                    .put("ok", true)
                    .put("preview", new JSONObject()
                        .put("id", preview.id())
                        .put("title", preview.title())
                        .put("ownerId", preview.ownerId())
                        .put("mimeType", preview.mimeType())
                        .put("sizeBytes", preview.sizeBytes())
                        .put("uploadedAt", preview.uploadedAt().toString())
                        .put("headText", preview.headText() == null ? "" : preview.headText())
                        .put("headBase64", Base64.getEncoder().encodeToString(preview.headBytes()))));
            } catch (NoSuchElementException error) {
                json(exchange, 404, new JSONObject()
                    .put("ok", false)
                    .put("message", "Scroll not found"));
            }
        }

        private void downloadScroll(HttpExchange exchange, ScrollId id) throws IOException {
            try {
                Scroll scroll = scrollService.download(id);
                Headers headers = exchange.getResponseHeaders();
                headers.set("Content-Type", scroll.type());
                headers.set("Content-Disposition", "attachment; filename=\"" + safeFileName(scroll.title(), scroll.type()) + "\"");
                headers.set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(200, scroll.content().length);
                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(scroll.content());
                } finally {
                    exchange.close();
                }
            } catch (NoSuchElementException error) {
                json(exchange, 404, new JSONObject()
                    .put("ok", false)
                    .put("message", "Scroll not found"));
            }
        }
    }

    private static final class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                methodNotAllowed(exchange, "GET");
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String resourcePath = switch (path) {
                case "/", "" -> "/web/index.html";
                case "/styles.css" -> "/web/styles.css";
                case "/app.js" -> "/web/app.js";
                default -> "/web/index.html";
            };

            try (InputStream resource = WebApp.class.getResourceAsStream(resourcePath)) {
                if (resource == null) {
                    json(exchange, 404, new JSONObject().put("error", "resource_not_found"));
                    return;
                }
                byte[] bytes = resource.readAllBytes();
                text(exchange, 200, contentTypeFor(resourcePath), bytes);
            }
        }

        private String contentTypeFor(String resourcePath) {
            if (resourcePath.endsWith(".css")) {
                return "text/css; charset=utf-8";
            }
            if (resourcePath.endsWith(".js")) {
                return "application/javascript; charset=utf-8";
            }
            return "text/html; charset=utf-8";
        }
    }

    private static JSONObject serializeScroll(Scroll scroll) {
        return new JSONObject()
            .put("id", scroll.id().value())
            .put("title", scroll.title())
            .put("ownerId", scroll.ownerId())
            .put("sizeBytes", scroll.sizeBytes())
            .put("type", scroll.type())
            .put("uploadedAt", scroll.uploadedAt().toString());
    }

    private static JSONObject serializeUser(User user) {
        return new JSONObject()
            .put("userId", user.getUserId())
            .put("username", user.getUsername())
            .put("email", user.getEmail())
            .put("phoneNumber", user.getPhoneNumber())
            .put("fullName", user.getFullName())
            .put("userType", user.getUserType());
    }

    private static String safeFileName(String title, String type) {
        String base = title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.isBlank()) {
            base = "scroll";
        }
        if ("application/pdf".equals(type)) {
            return base + ".pdf";
        }
        return base + ".txt";
    }
}
