package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Query;

public class ExistsCondition extends AbstractCondition {
    private Query query;

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    @Override
    public AbstractClause clone() {
        ExistsCondition clone = new ExistsCondition();
        clone.setEngine(getEngine());
        clone.setQuery(query != null ? query.clone() : null);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}

