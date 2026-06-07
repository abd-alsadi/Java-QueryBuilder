package com.core.querybuilder.Clauses.ConditionClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.BaseQuery;
import com.core.querybuilder.Query.Query;

public class SubQueryCondition<T extends BaseQuery<T>> extends AbstractCondition {
    private Object value;
    private String operator;
    private Query query;

    public Object getValue() {
        return value;
    }

    public void setValue(Object value) {
        this.value = value;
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
        SubQueryCondition<T> clone = new SubQueryCondition<>();
        clone.setEngine(getEngine());
        clone.setValue(value);
        clone.setOperator(operator);
        clone.setQuery(query != null ? query.clone() : null);
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
