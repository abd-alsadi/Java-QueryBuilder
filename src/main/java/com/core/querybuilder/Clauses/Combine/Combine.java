package com.core.querybuilder.Clauses.Combine;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Query;

public class Combine extends AbstractCombine {
    private Query query;
    private String operation;
    private boolean all = false;

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public boolean isAll() {
        return all;
    }

    public void setAll(boolean all) {
        this.all = all;
    }

    @Override
    public AbstractClause clone() {
        Combine clone = new Combine();
        clone.setEngine(getEngine());
        clone.setOperation(operation);
        clone.setComponent(getComponent());
        clone.setQuery(query != null ? query.clone() : null);
        clone.setAll(all);
        return clone;
    }
}
