package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class RawCondition extends AbstractCondition {
    private String expression;
    private Object[] bindings;

    public String getExpression() {
        return expression;
    }

    public void setExpression(String expression) {
        this.expression = expression;
    }

    public Object[] getBindings() {
        return bindings;
    }

    public void setBindings(Object[] bindings) {
        this.bindings = bindings;
    }

    @Override
    public AbstractClause clone() {
        RawCondition clone = new RawCondition();
        clone.setEngine(getEngine());
        clone.setExpression(expression);
        clone.setBindings(bindings != null ? bindings.clone() : null);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}