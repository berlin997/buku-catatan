import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonUtil {
    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null) return result;
        int len = json.length();
        int i = 0;

        while (i < len && json.charAt(i) != '{') i++;
        if (i >= len) return result;
        i++; // skip '{'

        while (i < len) {
            i = skipWs(json, i);
            if (i >= len || json.charAt(i) == '}') break;

            if (json.charAt(i) != '"') {
                i++;
                continue;
            }
            ParseString keyRes = readString(json, i);
            i = skipWs(json, keyRes.nextIndex);
            if (i >= len || json.charAt(i) != ':') break;
            i = skipWs(json, i + 1);
            if (i >= len) break;

            String val;
            char c = json.charAt(i);
            if (c == '"') {
                ParseString valRes = readString(json, i);
                val = valRes.value;
                i = valRes.nextIndex;
            } else {
                int start = i;
                while (i < len && json.charAt(i) != ',' && json.charAt(i) != '}') i++;
                val = json.substring(start, i).trim();
                if ("null".equals(val)) val = "";
            }
            result.put(keyRes.value, val);

            i = skipWs(json, i);
            if (i < len && json.charAt(i) == ',') i++;
        }
        return result;
    }

    public static List<Map<String, String>> parseArrayOfObjects(String json) {
        List<Map<String, String>> list = new ArrayList<>();
        if (json == null) return list;
        int len = json.length();
        boolean inString = false;
        boolean escaped = false;
        int depth = 0;
        int objStart = -1;

        for (int i = 0; i < len; i++) {
            char c = json.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
            } else {
                if (c == '"') {
                    inString = true;
                } else if (c == '{') {
                    if (depth == 0) objStart = i;
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0 && objStart >= 0) {
                        list.add(parseFlatObject(json.substring(objStart, i + 1)));
                        objStart = -1;
                    }
                }
            }
        }
        return list;
    }

    private static int skipWs(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return i;
    }

    private static ParseString readString(String s, int startQuote) {
        StringBuilder sb = new StringBuilder();
        int i = startQuote + 1;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                switch (next) {
                    case '"':  sb.append('"'); i += 2; break;
                    case '\\': sb.append('\\'); i += 2; break;
                    case '/':  sb.append('/'); i += 2; break;
                    case 'b':  sb.append('\b'); i += 2; break;
                    case 'f':  sb.append('\f'); i += 2; break;
                    case 'n':  sb.append('\n'); i += 2; break;
                    case 'r':  sb.append('\r'); i += 2; break;
                    case 't':  sb.append('\t'); i += 2; break;
                    case 'u':
                        if (i + 5 < s.length()) {
                            String hex = s.substring(i + 2, i + 6);
                            sb.append((char) Integer.parseInt(hex, 16));
                            i += 6;
                        } else {
                            i += 2;
                        }
                        break;
                    default:
                        sb.append(next);
                        i += 2;
                }
            } else if (c == '"') {
                return new ParseString(sb.toString(), i + 1);
            } else {
                sb.append(c);
                i++;
            }
        }
        return new ParseString(sb.toString(), i);
    }

    private static class ParseString {
        final String value;
        final int nextIndex;
        ParseString(String value, int nextIndex) {
            this.value = value;
            this.nextIndex = nextIndex;
        }
    }
}
