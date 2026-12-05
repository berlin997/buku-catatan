import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;

public class Main {
    private static final Path PUBLIC_DIR = Paths.get("public").toAbsolutePath().normalize();

    public static void main(String[] args) throws IOException {
        int port = 8080;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            try {
                port = Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {}
        }

        NoteStore store = new NoteStore("data/notes.json");
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        server.createContext("/api/notes", exchange -> handleApi(exchange, store));
        server.createContext("/", Main::handleStatic);

        server.start();
        System.out.println("Buku Catatan berjalan di http://localhost:" + port);
    }

    private static void handleApi(HttpExchange exchange, NoteStore store) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        String id = path.length() > "/api/notes/".length()
                ? path.substring("/api/notes/".length())
                : "";

        try {
            if ("GET".equalsIgnoreCase(method) && id.isEmpty()) {
                sendJson(exchange, 200, store.toJsonArray());
                return;
            }

            if ("POST".equalsIgnoreCase(method) && id.isEmpty()) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Map<String, String> data = JsonUtil.parseFlatObject(body);
                Note created = store.create(
                    data.getOrDefault("title", ""),
                    data.getOrDefault("body", ""),
                    data.getOrDefault("color", "default"),
                    "true".equalsIgnoreCase(data.getOrDefault("pinned", "false"))
                );
                sendJson(exchange, 201, created.toJson());
                return;
            }

            if ("PUT".equalsIgnoreCase(method) && !id.isEmpty()) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Map<String, String> data = JsonUtil.parseFlatObject(body);
                Optional<Note> updated = store.update(id, data);
                if (updated.isPresent()) {
                    sendJson(exchange, 200, updated.get().toJson());
                } else {
                    sendJson(exchange, 404, "{\"error\":\"Catatan tidak ditemukan\"}");
                }
                return;
            }

            if ("DELETE".equalsIgnoreCase(method) && !id.isEmpty()) {
                if (store.delete(id)) {
                    sendJson(exchange, 200, "{\"deleted\":true}");
                } else {
                    sendJson(exchange, 404, "{\"error\":\"Catatan tidak ditemukan\"}");
                }
                return;
            }

            sendJson(exchange, 405, "{\"error\":\"Method tidak didukung\"}");
        } catch (Exception e) {
            sendJson(exchange, 500, "{\"error\":\"" + Note.escapeJson(e.getMessage()) + "\"}");
        }
    }

    private static void handleStatic(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        String reqPath = exchange.getRequestURI().getPath();
        if ("/".equals(reqPath)) {
            reqPath = "/index.html";
        }

        Path file = PUBLIC_DIR.resolve(reqPath.substring(1)).normalize();
        if (!file.startsWith(PUBLIC_DIR) || !Files.exists(file) || Files.isDirectory(file)) {
            sendText(exchange, 404, "404 Not Found");
            return;
        }

        byte[] bytes = Files.readAllBytes(file);
        exchange.getResponseHeaders().set("Content-Type", contentType(file.toString()));
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String contentType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=UTF-8";
        if (path.endsWith(".css")) return "text/css; charset=UTF-8";
        if (path.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (path.endsWith(".json")) return "application/json; charset=UTF-8";
        return "application/octet-stream";
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendText(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
