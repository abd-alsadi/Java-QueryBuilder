package com.core.querybuilder.Clauses.FromClause;

import java.util.*;

import com.core.querybuilder.Clauses.AbstractClause;

public class AdHocTableFromClause extends AbstractFrom {
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private List<String> columns = new ArrayList();
    private List<Object> values = new ArrayList<>();

    public List<String> getColumns() {
        return columns;
    }

    public void setColumns(List<String> columns) {
        this.columns = columns;
    }

    public List<Object> getValues() {
        return values;
    }

    public void setValues(List<Object> values) {
        this.values = values;
    }

    @Override
    public AbstractClause clone() {
        AdHocTableFromClause clone = new AdHocTableFromClause();
        clone.setEngine(getEngine());
        clone.setAlias(alias);
        clone.setColumns(new ArrayList<>(columns));
        clone.setValues(new ArrayList<>(values));
        clone.setComponent(getComponent());
        return clone;
    }
}