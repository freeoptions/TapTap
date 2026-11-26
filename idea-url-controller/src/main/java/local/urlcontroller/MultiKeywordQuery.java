package local.urlcontroller;

import java.util.Arrays;
import java.util.regex.Pattern;

/** Converts space-separated literal keywords into a single-line AND expression. */
public final class MultiKeywordQuery {
    private MultiKeywordQuery() {}

    public static String regex(String input, boolean wholeWords) {
        String[] expressions = keywordExpressions(input, wholeWords);
        if (expressions.length == 0) return "(?!)";
        StringBuilder expression = new StringBuilder("(?m)^");
        for (String keyword : expressions) {
            expression.append("(?=[^\\r\\n]*").append(keyword).append(')');
        }
        return expression.append("[^\\r\\n]+").toString();
    }

    static String[] keywordExpressions(String input, boolean wholeWords) {
        if (input.indexOf('\r') >= 0 || input.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("多关键词查询不能包含换行");
        }
        return Arrays.stream(input.split("[ \t]+"))
                .filter(token -> !token.isEmpty())
                .map(token -> {
                    String literal = Pattern.quote(token);
                    return wholeWords ? "(?<![\\p{L}\\p{N}_])" + literal + "(?![\\p{L}\\p{N}_])" : literal;
                })
                .toArray(String[]::new);
    }
}
