package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Query;

public class InQueryCondition extends AbstractCondition {
    private Query query;
    private String column;

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    @Override
    public AbstractClause clone() {
        InQueryCondition clone = new InQueryCondition();
        clone.setEngine(getEngine());
        clone.setColumn(column);
        clone.setQuery(query != null ? query.clone() : null);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
