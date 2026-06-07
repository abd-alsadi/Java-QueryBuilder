package com.core.querybuilder.Clauses;

public class OffsetClause extends AbstractClause {
    private long offset = 0;

    public long getOffset() {
        return offset;
    }

    public void setOffset(long offset) {
        this.offset = offset > 0 ? offset : this.offset;
    }

    public boolean hasOffset() {
        return offset > 0;
    }

    public OffsetClause clear() {
        offset = 0;
        return this;
    }

    @Override
    public AbstractClause clone() {
        OffsetClause clone = new OffsetClause();
        clone.setEngine(getEngine());
        clone.setOffset(offset);
        clone.setComponent(getComponent());
        return clone;
    }
}