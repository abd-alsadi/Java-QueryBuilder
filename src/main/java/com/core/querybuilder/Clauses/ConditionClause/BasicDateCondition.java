package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class BasicDateCondition extends BasicCondition {
    private String part;

    public String getPart() {
        return part;
    }

    public void setPart(String part) {
        this.part = part;
    }

    @Override
    public AbstractClause clone() {
        BasicDateCondition clone = new BasicDateCondition();
        clone.setEngine(getEngine());
        clone.setColumn(getColumn());
        clone.setOperator(getOperator());
        clone.setValue(getValue());
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setPart(part);
        clone.setComponent(getComponent());
        return clone;
    }
}
