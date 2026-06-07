package com.core.querybuilder.Clauses.ColumnClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class Column extends AbstractColumn {
    private String name;

    public Column(){}
    public Column(String name){
        this.name=name;
    }
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public AbstractClause clone() {
        Column clone = new Column();
        clone.setEngine(getEngine());
        clone.setName(name);
        clone.setComponent(getComponent());
        return clone;
    }
}
