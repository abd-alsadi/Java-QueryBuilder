package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.BaseQuery;
import com.core.querybuilder.Query.Query;

public class QueryCondition<T extends BaseQuery<T>> extends AbstractCondition {
    private String column;
    private String operator;
    private Query query;

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    @Override
    public AbstractClause clone() {
        QueryCondition<T> clone = new QueryCondition<>();
        clone.setEngine(getEngine());
        clone.setColumn(column);
        clone.setOperator(operator);
        clone.setQuery(query != null ? query.clone() : null);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
