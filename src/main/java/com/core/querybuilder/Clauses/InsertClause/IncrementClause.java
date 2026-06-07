package com.core.querybuilder.Clauses.InsertClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class IncrementClause extends InsertClause {
    private String column;
    private int value = 1;

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = value;
    }

    @Override
    public AbstractClause clone() {
        IncrementClause clone = new IncrementClause();
        clone.setEngine(getEngine());
        clone.setComponent(getComponent());
        clone.setColumn(column);
        clone.setValue(value);
        return clone;
    }
}