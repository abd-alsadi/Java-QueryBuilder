package com.core.querybuilder.Clauses;

import java.util.ArrayList;
import java.util.List;

public class AggregateClause extends AbstractClause {
    private List<String> columns = new ArrayList<>();
    private String type;

    public List<String> getColumns() {
        return columns;
    }

    public void setColumns(List<String> columns) {
        this.columns = columns;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    @Override
    public AbstractClause clone() {
        AggregateClause clone = new AggregateClause();
        clone.setEngine(getEngine());
        clone.setType(type);
        clone.setColumns(new ArrayList<>(columns));
        clone.setComponent(getComponent());
        return clone;
    }
}