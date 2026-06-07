package com.core.querybuilder.Clauses.OrderClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class RawOrderBy extends AbstractOrderBy {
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
        RawOrderBy clone = new RawOrderBy();
        clone.setEngine(getEngine());
        clone.setComponent(getComponent());
        clone.setExpression(expression);
        clone.setBindings(bindings != null ? bindings.clone() : null);
        return clone;
    }
}
