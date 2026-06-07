package com.core.querybuilder.Clauses.OrderClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class OrderBy extends AbstractOrderBy {
    private String column;
    private boolean ascending = true;

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public boolean isAscending() {
        return ascending;
    }

    public void setAscending(boolean ascending) {
        this.ascending = ascending;
    }

    @Override
    public AbstractClause clone() {
        OrderBy clone = new OrderBy();
        clone.setEngine(getEngine());
        clone.setComponent(getComponent());
        clone.setColumn(column);
        clone.setAscending(ascending);
        return clone;
    }
}
