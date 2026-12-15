package local.links;

import java.util.ArrayList;
import java.util.List;

final class Urls {

    record Found(int column, String url) {
    }

    private static final String STOPS = "<>\"'`]";
    private static final String TRAILING = ".,;:!?";

    private Urls() {
    }

    static List<Found> find(String line) {
        List<Found> found = new ArrayList<>();
        int from = 0;
        while (true) {
            int start = next(line, from);
            if (start < 0) {
                return found;
            }
            int end = start;
            int depth = 0;
            while (end < line.length() && !stops(line.charAt(end))) {
                char c = line.charAt(end);
                if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    if (depth == 0) {
                        break;
                    }
                    depth--;
                }
                end++;
            }
            String url = trim(line.substring(start, end));
            if (url.indexOf("://") + 3 < url.length()) {
                found.add(new Found(start + 1, url));
            }
            from = end;
        }
    }

    static String withoutFragment(String url) {
        int hash = url.indexOf('#');
        return hash < 0 ? url : url.substring(0, hash);
    }

    static boolean under(String url, String base) {
        if (!url.startsWith(base)) {
            return false;
        }
        if (url.length() == base.length() || base.endsWith("/")) {
            return true;
        }
        return "/?#".indexOf(url.charAt(base.length())) >= 0;
    }

    private static int next(String line, int from) {
        int http = line.indexOf("http://", from);
        int https = line.indexOf("https://", from);
        if (http < 0) {
            return https;
        }
        if (https < 0) {
            return http;
        }
        return Math.min(http, https);
    }

    private static boolean stops(char c) {
        return Character.isWhitespace(c) || STOPS.indexOf(c) >= 0;
    }

    private static String trim(String url) {
        String trimmed = url;
        while (!trimmed.isEmpty() && TRAILING.indexOf(trimmed.charAt(trimmed.length() - 1)) >= 0) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
