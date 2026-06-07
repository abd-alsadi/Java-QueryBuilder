package com.core.querybuilder.Query;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class Helper {
    private Helper() {}

    public static boolean isArray(Object value) {
        if (value instanceof String) {
            return false;
        }
        if (value instanceof byte[]) {
            return false;
        }
        return value instanceof Iterable || (value != null && value.getClass().isArray());
    }

    @SuppressWarnings("unchecked")
    public static List<Object> flatten(Iterable<Object> array) {
        List<Object> result = new ArrayList<>();
        for (Object item : array) {
            if (isArray(item)) {
                if (item instanceof Iterable) {
                    for (Object sub : (Iterable<Object>) item) {
                        result.add(sub);
                    }
                } else if (item.getClass().isArray()) {
                    Object[] arr = (Object[]) item;
                    result.addAll(Arrays.asList(arr));
                }
            } else {
                result.add(item);
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> flattenDeep(Iterable<Object> array) {
        List<Object> result = new ArrayList<>();
        for (Object o : array) {
            if (isArray(o)) {
                if (o instanceof Iterable) {
                    result.addAll(flattenDeep((Iterable<Object>) o));
                } else if (o.getClass().isArray()) {
                    result.addAll(flattenDeep(Arrays.asList((Object[]) o)));
                }
            } else {
                result.add(o);
            }
        }
        return result;
    }

    public static List<Integer> allIndexesOf(String str, String value) {
        List<Integer> indexes = new ArrayList<>();
        if (value == null || value.isEmpty()) {
            return indexes;
        }
        int index = 0;
        while ((index = str.indexOf(value, index)) != -1) {
            indexes.add(index);
            index += value.length();
        }
        return indexes;
    }

    public static String replaceAll(String subject, String match, String escapeCharacter, java.util.function.Function<Integer, String> callback) {
        if (subject == null || subject.isEmpty() || !subject.contains(match)) {
            return subject;
        }
        String escapedMatch = Pattern.quote(match);
        String pattern = String.format("(?<!%s)%s", Pattern.quote(escapeCharacter), escapedMatch);
        String[] splitted = subject.split(pattern);
        StringBuilder result = new StringBuilder(splitted[0]);
        for (int i = 1; i < splitted.length; i++) {
            result.append(callback.apply(i - 1)).append(splitted[i]);
        }
        return result.toString();
    }

    public static String removeEscapeCharacter(String subject, String match, String escapeCharacter) {
        Pattern escapedRegex = Pattern.compile(Pattern.quote(escapeCharacter) + Pattern.quote(match));
        return escapedRegex.matcher(subject).replaceAll(match);
    }

    public static String joinArray(String glue, Iterable<?> array) {
        List<String> result = new ArrayList<>();
        for (Object item : array) {
            result.add(item.toString());
        }
        return String.join(glue, result);
    }

    public static String expandParameters(String sql, String placeholder, String escapeCharacter, Object[] bindings) {
        return replaceAll(sql, placeholder, escapeCharacter, i -> {
            Object parameter = bindings[i];
            if (isArray(parameter)) {
                int count = enumerableCount(parameter);
                return String.join(",", Collections.nCopies(count, placeholder));
            }
            return placeholder;
        });
    }

    @SuppressWarnings("unused")
    public static int enumerableCount(Object obj) {
        int count = 0;
        if (obj instanceof Iterable) {
            for (Object ignored : (Iterable<?>) obj) {
                count++;
            }
        } else if (obj != null && obj.getClass().isArray()) {
            count = ((Object[]) obj).length;
        }
        return count;
    }

    public static List<String> expandExpression(String expression) {
        Pattern regex = Pattern.compile("^(?:\\w+\\.){1,2}\\{([^}]*)\\}");
        Matcher matcher = regex.matcher(expression);
        if (!matcher.find()) {
            return Collections.singletonList(expression);
        }
        String table = expression.substring(0, expression.indexOf(".{"));
        String captures = matcher.group(1);
        return Arrays.stream(captures.split("\\s*,\\s*"))
            .map(col -> table + "." + col.trim())
            .collect(Collectors.toList());
    }

    public static List<String> repeat(String str, int count) {
        return Collections.nCopies(count, str);
    }

    public static String replaceIdentifierUnlessEscaped(String input, String escapeCharacter, String identifier, String newIdentifier) {
        Pattern nonEscapedRegex = Pattern.compile(String.format("(?<!%s)%s", Pattern.quote(escapeCharacter), Pattern.quote(identifier)));
        String nonEscapedReplace = nonEscapedRegex.matcher(input).replaceAll(newIdentifier);
        Pattern escapedRegex = Pattern.compile(Pattern.quote(escapeCharacter) + Pattern.quote(identifier));
        return escapedRegex.matcher(nonEscapedReplace).replaceAll(identifier);
    }
}