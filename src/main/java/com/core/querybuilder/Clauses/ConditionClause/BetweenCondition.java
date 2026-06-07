package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class BetweenCondition<T> extends AbstractCondition {
    private String column;
    private T higher;
    private T lower;

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public T getHigher() {
        return higher;
    }

    public void setHigher(T higher) {
        this.higher = higher;
    }

    public T getLower() {
        return lower;
    }

    public void setLower(T lower) {
        this.lower = lower;
    }

    @Override
    public AbstractClause clone() {
        BetweenCondition<T> clone = new BetweenCondition<>();
        clone.setEngine(getEngine());
        clone.setColumn(column);
        clone.setHigher(higher);
        clone.setLower(lower);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
