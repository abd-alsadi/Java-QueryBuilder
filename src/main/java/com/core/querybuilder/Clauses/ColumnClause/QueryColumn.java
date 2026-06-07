package com.core.querybuilder.Clauses.ColumnClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Query;

public class QueryColumn extends AbstractColumn {
    private Query query;

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    @Override
    public AbstractClause clone() {
        QueryColumn clone = new QueryColumn();
        clone.setEngine(getEngine());
        clone.setQuery(query != null ? query.clone() : null);
        clone.setComponent(getComponent());
        return clone;
    }
}