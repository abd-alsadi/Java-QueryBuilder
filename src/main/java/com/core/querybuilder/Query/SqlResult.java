package com.core.querybuilder.Query;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;

public class SqlResult {
    private final String parameterPlaceholder;
    private final String escapeCharacter;
    private Query query;
    private String rawSql = "";
    private List<Object> bindings = new ArrayList<>();
    private String sql = "";
    private Map<String, Object> namedBindings = new LinkedHashMap<>();

    private static final Set<Class<?>> NUMBER_TYPES = Set.of(
        Integer.class, Long.class, Double.class, Float.class, Short.class
    );
    private static final DateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");
    private static final DateFormat DATE_TIME_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    static {
        DATE_FORMAT.setTimeZone(TimeZone.getTimeZone("UTC"));
        DATE_TIME_FORMAT.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    public SqlResult(String parameterPlaceholder, String escapeCharacter) {
        this.parameterPlaceholder = parameterPlaceholder;
        this.escapeCharacter = escapeCharacter;
    }

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    public String getRawSql() {
        return rawSql;
    }

    public void setRawSql(String rawSql) {
        this.rawSql = rawSql;
    }

    public List<Object> getBindings() {
        return bindings;
    }

    public void setBindings(List<Object> bindings) {
        this.bindings = bindings;
    }

    public String getSql() {
        return sql;
    }

    public void setSql(String sql) {
        this.sql = sql;
    }

    public Map<String, Object> getNamedBindings() {
        return namedBindings;
    }

    public void setNamedBindings(Map<String, Object> namedBindings) {
        this.namedBindings = namedBindings;
    }

    @Override
    public String toString() {
        List<Object> deepParameters = Helper.flatten(bindings);
        String result = Helper.replaceAll(rawSql, parameterPlaceholder, escapeCharacter, i -> {
            if (i >= deepParameters.size()) {
                throw new RuntimeException("Failed to retrieve binding at index " + i);
            }
            Object value = deepParameters.get(i);
            return changeToSqlValue(value);
        });
        return Helper.removeEscapeCharacter(result, parameterPlaceholder, escapeCharacter);
    }

    private String changeToSqlValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (Helper.isArray(value)) {
            return Helper.joinArray(",", (Iterable<?>) value);
        }
        if (NUMBER_TYPES.contains(value.getClass())) {
            return value.toString();
        }
        if (value instanceof Date) {
            Date date = (Date) value;
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            boolean isDateOnly = cal.get(Calendar.HOUR_OF_DAY) == 0 && 
                                 cal.get(Calendar.MINUTE) == 0 && 
                                 cal.get(Calendar.SECOND) == 0;
            if (isDateOnly) {
                return "'" + DATE_FORMAT.format(date) + "'";
            }
            return "'" + DATE_TIME_FORMAT.format(date) + "'";
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? "true" : "false";
        }
        if (value instanceof Enum) {
            return ((Enum<?>) value).ordinal() + " /* " + value + " */";
        }
        return "'" + value.toString().replace("'", "''") + "'";
    }
}