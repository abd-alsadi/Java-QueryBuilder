package com.core.querybuilder.Query;

public class UnsafeLiteral {
    private String value;

    public void init(String value, boolean replaceQuotes) {
        if (value == null) {
            value = "";
        }
        if (replaceQuotes) {
            value = value.replace("'", "''");
        }
        this.value = value;
    }

    public UnsafeLiteral(String value, boolean replaceQuotes) {
      init(value,replaceQuotes);
    }

    public UnsafeLiteral(String value) {
   init(value,true);
    }
    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}