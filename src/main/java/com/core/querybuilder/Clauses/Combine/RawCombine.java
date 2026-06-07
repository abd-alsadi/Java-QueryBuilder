package com.core.querybuilder.Clauses.Combine;

import com.core.querybuilder.Clauses.AbstractClause;

public class RawCombine extends AbstractCombine {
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
        RawCombine clone = new RawCombine();
        clone.setEngine(getEngine());
        clone.setComponent(getComponent());
        clone.setExpression(expression);
        clone.setBindings(bindings != null ? bindings.clone() : null);
        return clone;
    }
}