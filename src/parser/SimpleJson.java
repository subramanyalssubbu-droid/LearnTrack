package parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Pattern;

public final class SimpleJson {
    private static final Pattern NUMBER = Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");

    private SimpleJson() {}

    public static String stringify(Object value) {
        if (value == null) return "null";
        if (value instanceof String text) return quote(text);
        if (value instanceof Boolean || value instanceof Number) return value.toString();
        if (value instanceof Map<?, ?> map) {
            StringJoiner entries = new StringJoiner(",", "{", "}");
            map.forEach((key, item) -> entries.add(quote((String) key) + ":" + stringify(item)));
            return entries.toString();
        }
        if (value instanceof Iterable<?> items) {
            StringJoiner elements = new StringJoiner(",", "[", "]");
            items.forEach(item -> elements.add(stringify(item)));
            return elements.toString();
        }
        throw new IllegalArgumentException("Unsupported JSON value");
    }

    private static String quote(String text) {
        StringBuilder output = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> output.append("\\\"");
                case '\\' -> output.append("\\\\");
                default -> {
                    if (ch < 32 || Character.isSurrogate(ch)) {
                        output.append(String.format("\\u%04x", (int) ch));
                    } else {
                        output.append(ch);
                    }
                }
            }
        }
        return output.append('"').toString();
    }

    public static Map<?, ?> object(String json) {
        Reader reader = new Reader(json);
        Object value = reader.value(0);
        reader.space();
        if (reader.index != json.length() || !(value instanceof Map<?, ?> map)) throw invalid();
        return map;
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid JSON");
    }

    private static final class Reader {
        private final String text;
        private int index;

        private Reader(String text) {
            if (text == null) throw invalid();
            this.text = text;
        }

        private void space() {
            while (index < text.length() && " \r\n\t".indexOf(text.charAt(index)) >= 0) index++;
        }

        private boolean take(char expected) {
            space();
            if (index == text.length() || text.charAt(index) != expected) return false;
            index++;
            return true;
        }

        private void require(char expected) {
            if (!take(expected)) throw invalid();
        }

        private Object value(int depth) {
            space();
            if (index == text.length() || depth > 64) throw invalid();
            return switch (text.charAt(index)) {
                case '{' -> readObject(depth + 1);
                case '[' -> readArray(depth + 1);
                case '"' -> readString();
                case 't' -> literal("true", true);
                case 'f' -> literal("false", false);
                case 'n' -> literal("null", null);
                default -> readNumber();
            };
        }

        private Object literal(String word, Object value) {
            if (!text.startsWith(word, index)) throw invalid();
            index += word.length();
            return value;
        }

        private java.math.BigDecimal readNumber() {
            var matcher = NUMBER.matcher(text).region(index, text.length());
            if (!matcher.lookingAt()) throw invalid();
            index = matcher.end();
            return new java.math.BigDecimal(matcher.group());
        }

        private Map<String, Object> readObject(int depth) {
            require('{');
            Map<String, Object> map = new LinkedHashMap<>();
            if (take('}')) return map;
            do {
                String key = readString();
                require(':');
                if (map.containsKey(key)) throw invalid();
                map.put(key, value(depth));
            } while (take(','));
            require('}');
            return map;
        }

        private List<Object> readArray(int depth) {
            require('[');
            List<Object> list = new ArrayList<>();
            if (take(']')) return list;
            do {
                list.add(value(depth));
            } while (take(','));
            require(']');
            return list;
        }

        private String readString() {
            require('"');
            StringBuilder output = new StringBuilder();
            while (index < text.length()) {
                char ch = text.charAt(index++);
                if (ch == '"') return output.toString();
                if (ch < 32) throw invalid();
                output.append(ch == '\\' ? escape() : ch);
            }
            throw invalid();
        }

        private char escape() {
            if (index == text.length()) throw invalid();
            return switch (text.charAt(index++)) {
                case '"', '\\', '/' -> text.charAt(index - 1);
                case 'b' -> '\b';
                case 'f' -> '\f';
                case 'n' -> '\n';
                case 'r' -> '\r';
                case 't' -> '\t';
                case 'u' -> unicode();
                default -> throw invalid();
            };
        }

        private char unicode() {
            if (index + 4 > text.length()) throw invalid();
            String hex = text.substring(index, index + 4);
            if (!hex.matches("[0-9A-Fa-f]{4}")) throw invalid();
            index += 4;
            return (char) Integer.parseInt(hex, 16);
        }
    }
}
