package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class NullCondition extends AbstractCondition {
    private String column;

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    @Override
    public AbstractClause clone() {
        NullCondition clone = new NullCondition();
        clone.setEngine(getEngine());
        clone.setColumn(column);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
