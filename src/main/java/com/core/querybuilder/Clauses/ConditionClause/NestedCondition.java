package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.BaseQuery;

public class NestedCondition<T extends BaseQuery<T>> extends AbstractCondition {
    private T query;

    public T getQuery() {
        return query;
    }

    public void setQuery(T query) {
        this.query = query;
    }

    @Override
    public AbstractClause clone() {
        NestedCondition<T> clone = new NestedCondition<>();
        clone.setEngine(getEngine());
        clone.setQuery(query != null ? (T) query.clone() : null);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
