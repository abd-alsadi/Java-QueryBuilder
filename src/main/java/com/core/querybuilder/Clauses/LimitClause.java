package com.core.querybuilder.Clauses;

public class LimitClause extends AbstractClause {
    private int limit = 0;

    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit > 0 ? limit : this.limit;
    }

    public boolean hasLimit() {
        return limit > 0;
    }

    public LimitClause clear() {
        limit = 0;
        return this;
    }

    @Override
    public AbstractClause clone() {
        LimitClause clone = new LimitClause();
        clone.setEngine(getEngine());
        clone.setLimit(limit);
        clone.setComponent(getComponent());
        return clone;
    }
}