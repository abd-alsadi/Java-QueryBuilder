package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class BasicCondition extends AbstractCondition {
    private String column;
    private String operator;
    private Object value;

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
    }

    @Override
    public AbstractClause clone() {
        BasicCondition clone = new BasicCondition();
        clone.setEngine(getEngine());
        clone.setColumn(column);
        clone.setOperator(operator);
        clone.setValue(value);
        clone.setOr(isOr);
        clone.setNot(isNot);
        clone.setComponent(getComponent());
        return clone;
    }
}
