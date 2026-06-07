package com.core.querybuilder.Clauses.ConditionClause;

import java.util.ArrayList;
import java.util.List;

import com.core.querybuilder.Clauses.AbstractClause;

public class InCondition<T> extends AbstractCondition {
    private String column;
    private List<T> values = new ArrayList<T>();

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public List<T> getValues() {
        return values;
    }

    public void setValues(List<T> values) {
        this.values = values;
    }

    @Override
    public AbstractClause clone() {
        InCondition<T> clone = new InCondition<>();
        clone.setEngine(getEngine());
        clone.setColumn(column);
        clone.setValues(new ArrayList<>(values));
        clone.setOr(isOr());
        clone.setNot(isNot());
        clone.setComponent(getComponent());
        return clone;
    }
}
