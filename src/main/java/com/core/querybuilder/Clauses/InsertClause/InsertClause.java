package com.core.querybuilder.Clauses.InsertClause;

import java.util.ArrayList;
import java.util.List;

import com.core.querybuilder.Clauses.AbstractClause;

public class InsertClause extends AbstractInsertClause  {
    private List<String> columns = new ArrayList<>();
    private List<Object> values = new ArrayList<>();
    private boolean returnId = false;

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

    public boolean isReturnId() {
        return returnId;
    }

    public void setReturnId(boolean returnId) {
        this.returnId = returnId;
    }

    @Override
    public AbstractClause clone() {
        InsertClause clone = new InsertClause();
        clone.setEngine(getEngine());
        clone.setComponent(getComponent());
        clone.setColumns(new ArrayList<>(columns));
        clone.setValues(new ArrayList<>(values));
        clone.setReturnId(returnId);
        return clone;
    }
}
