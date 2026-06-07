package com.core.querybuilder.Clauses.FromClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class FromClause extends AbstractFrom {
    private String table;

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    @Override
    public String getAlias() {
        if (table != null && table.toLowerCase().contains(" as ")) {
            String[] segments = table.split("\\s+");
            if (segments.length >= 3) {
                return segments[2];
            }
        }
        return table;
    }

    @Override
    public AbstractClause clone() {
        FromClause clone = new FromClause();
        clone.setEngine(getEngine());
        clone.setAlias(getAlias());
        clone.setTable(table);
        clone.setComponent(getComponent());
        return clone;
    }
}
