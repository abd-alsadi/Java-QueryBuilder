package com.core.querybuilder.Query;

public final class Expressions {
    private Expressions() {}

    public static Variable variable(String name) {
        return new Variable(name);
    }

    public static UnsafeLiteral unsafeLiteral(String value, boolean replaceQuotes) {
        return new UnsafeLiteral(value, replaceQuotes);
    }

    public static UnsafeLiteral unsafeLiteral(String value) {
        return new UnsafeLiteral(value, true);
    }
}