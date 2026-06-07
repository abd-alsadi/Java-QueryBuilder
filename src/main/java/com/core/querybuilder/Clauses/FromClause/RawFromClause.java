package com.core.querybuilder.Clauses.FromClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class RawFromClause extends AbstractFrom {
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
        RawFromClause clone = new RawFromClause();
        clone.setEngine(getEngine());
        clone.setAlias(alias);
        clone.setExpression(expression);
        clone.setBindings(bindings != null ? bindings.clone() : null);
        clone.setComponent(getComponent());
        return clone;
    }
}
