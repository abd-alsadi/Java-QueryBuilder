package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class TwoColumnsCondition extends AbstractCondition {
    private String first;
    private String operator;
    private String second;

    public String getFirst() {
        return first;
    }

    public void setFirst(String first) {
        this.first = first;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getSecond() {
        return second;
    }

    public void setSecond(String second) {
        this.second = second;
    }

    @Override
    public AbstractClause clone() {
        TwoColumnsCondition clone = new TwoColumnsCondition();
        clone.setEngine(getEngine());
        clone.setFirst(first);
        clone.setOperator(operator);
        clone.setSecond(second);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
