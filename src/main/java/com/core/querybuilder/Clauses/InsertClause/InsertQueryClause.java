package com.core.querybuilder.Clauses.InsertClause;

import java.util.ArrayList;
import java.util.List;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Query;

public class InsertQueryClause extends AbstractInsertClause {
    private List<String> columns = new ArrayList<>();
    private Query query;

    public List<String> getColumns() {
        return columns;
    }

    public void setColumns(List<String> columns) {
        this.columns = columns;
    }

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    @Override
    public AbstractClause clone() {
        InsertQueryClause clone = new InsertQueryClause();
        clone.setEngine(getEngine());
        clone.setComponent(getComponent());
        clone.setColumns(new ArrayList<>(columns));
        clone.setQuery(query != null ? query.clone() : null);
        return clone;
    }
}
