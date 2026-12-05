public class Note {
    private String id;
    private String title;
    private String body;
    private String color;
    private boolean pinned;
    private long createdAt;
    private long updatedAt;

    public Note(String id, String title, String body, String color, boolean pinned, long createdAt, long updatedAt) {
        this.id = id;
        this.title = title != null ? title : "";
        this.body = body != null ? body : "";
        this.color = (color != null && !color.isEmpty()) ? color : "default";
        this.pinned = pinned;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getColor() { return color; }
    public boolean isPinned() { return pinned; }
    public long getCreatedAt() { return createdAt; }
    public long getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title != null ? title : ""; }
    public void setBody(String body) { this.body = body != null ? body : ""; }
    public void setColor(String color) { this.color = (color != null && !color.isEmpty()) ? color : "default"; }
    public void setPinned(boolean pinned) { this.pinned = pinned; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public String toJson() {
        return "{"
            + "\"id\":\"" + escapeJson(id) + "\","
            + "\"title\":\"" + escapeJson(title) + "\","
            + "\"body\":\"" + escapeJson(body) + "\","
            + "\"color\":\"" + escapeJson(color) + "\","
            + "\"pinned\":" + pinned + ","
            + "\"createdAt\":" + createdAt + ","
            + "\"updatedAt\":" + updatedAt
            + "}";
    }

    public static String escapeJson(String value) {
        if (value == null) return "";
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
