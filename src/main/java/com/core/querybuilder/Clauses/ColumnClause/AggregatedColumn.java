package com.core.querybuilder.Clauses.ColumnClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Query;

public class AggregatedColumn extends AbstractColumn {
    private Query filter;
    private String aggregate;
    private AbstractColumn column;

    public Query getFilter() {
        return filter;
    }

    public void setFilter(Query filter) {
        this.filter = filter;
    }

    public String getAggregate() {
        return aggregate;
    }

    public void setAggregate(String aggregate) {
        this.aggregate = aggregate;
    }

    public AbstractColumn getColumn() {
        return column;
    }

    public void setColumn(AbstractColumn column) {
        this.column = column;
    }

    @Override
    public AbstractClause clone() {
        AggregatedColumn clone = new AggregatedColumn();
        clone.setEngine(getEngine());
        clone.setFilter(filter != null ? filter.clone() : null);
        clone.setColumn(column != null ? (AbstractColumn) column.clone() : null);
        clone.setAggregate(aggregate);
        clone.setComponent(getComponent());
        return clone;
    }
}
