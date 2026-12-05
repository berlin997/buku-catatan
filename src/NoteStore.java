import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class NoteStore {
    private final Path dataFile;
    private final List<Note> notes = new ArrayList<>();

    public NoteStore(String filePath) {
        this.dataFile = Paths.get(filePath);
        load();
    }

    public synchronized List<Note> findAll() {
        List<Note> sorted = new ArrayList<>(notes);
        sorted.sort(Comparator.comparing(Note::isPinned).reversed()
                .thenComparing(Comparator.comparingLong(Note::getUpdatedAt).reversed()));
        return sorted;
    }

    public synchronized Note create(String title, String body, String color, boolean pinned) {
        long now = System.currentTimeMillis();
        String id = "note_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Note note = new Note(id, title, body, color, pinned, now, now);
        notes.add(0, note);
        save();
        return note;
    }

    public synchronized Optional<Note> update(String id, Map<String, String> fields) {
        for (Note note : notes) {
            if (note.getId().equals(id)) {
                if (fields.containsKey("title")) note.setTitle(fields.get("title"));
                if (fields.containsKey("body")) note.setBody(fields.get("body"));
                if (fields.containsKey("color")) note.setColor(fields.get("color"));
                if (fields.containsKey("pinned")) note.setPinned("true".equalsIgnoreCase(fields.get("pinned")));
                note.setUpdatedAt(System.currentTimeMillis());
                save();
                return Optional.of(note);
            }
        }
        return Optional.empty();
    }

    public synchronized boolean delete(String id) {
        boolean removed = notes.removeIf(n -> n.getId().equals(id));
        if (removed) {
            save();
        }
        return removed;
    }

    public synchronized String toJsonArray() {
        List<Note> list = findAll();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(list.get(i).toJson());
        }
        sb.append("]");
        return sb.toString();
    }

    private void load() {
        notes.clear();
        if (!Files.exists(dataFile)) {
            create(
                "Selamat Datang di Buku Catatan (Java)",
                "Catatan ini disimpan otomatis oleh server Java ke file data/notes.json.\n\n"
                    + "Fitur:\n"
                    + "- Tambah, edit, dan hapus catatan\n"
                    + "- Sematkan catatan penting & label warna\n"
                    + "- Pencarian cepat & ekspor ke .txt\n"
                    + "- Mode terang dan gelap",
                "sky",
                true
            );
            return;
        }
        try {
            String content = Files.readString(dataFile, StandardCharsets.UTF_8).trim();
            if (content.startsWith("[") && content.endsWith("]")) {
                List<Map<String, String>> items = JsonUtil.parseArrayOfObjects(content);
                for (Map<String, String> item : items) {
                    String id = item.getOrDefault("id", "note_" + System.nanoTime());
                    String title = item.getOrDefault("title", "");
                    String body = item.getOrDefault("body", "");
                    String color = item.getOrDefault("color", "default");
                    boolean pinned = "true".equalsIgnoreCase(item.getOrDefault("pinned", "false"));
                    long createdAt = parseLong(item.get("createdAt"), System.currentTimeMillis());
                    long updatedAt = parseLong(item.get("updatedAt"), createdAt);
                    notes.add(new Note(id, title, body, color, pinned, createdAt, updatedAt));
                }
            }
        } catch (IOException e) {
            System.err.println("Gagal membaca data catatan: " + e.getMessage());
        }
    }

    private void save() {
        try {
            Path parent = dataFile.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            Files.writeString(dataFile, toJsonArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Gagal menyimpan data catatan: " + e.getMessage());
        }
    }

    private long parseLong(String value, long fallback) {
        if (value == null) return fallback;
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
