package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class BooleanCondition extends AbstractCondition {
    private String column;
    private boolean value;

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public boolean isValue() {
        return value;
    }

    public void setValue(boolean value) {
        this.value = value;
    }

    @Override
    public AbstractClause clone() {
        BooleanCondition clone = new BooleanCondition();
        clone.setEngine(getEngine());
        clone.setColumn(column);
        clone.setValue(value);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
