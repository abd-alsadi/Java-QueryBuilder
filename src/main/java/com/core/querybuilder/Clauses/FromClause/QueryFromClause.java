package com.core.querybuilder.Clauses.FromClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Query;

public class QueryFromClause extends AbstractFrom {
    private Query query;

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    @Override
    public String getAlias() {
        if (alias != null && !alias.isEmpty()) {
            return alias;
        }
        return query != null ? query.getQueryAlias() : null;
    }

    @Override
    public AbstractClause clone() {
        QueryFromClause clone = new QueryFromClause();
        clone.setEngine(getEngine());
        clone.setAlias(getAlias());
        clone.setQuery(query != null ? query.clone() : null);
        clone.setComponent(getComponent());
        return clone;
    }
}

