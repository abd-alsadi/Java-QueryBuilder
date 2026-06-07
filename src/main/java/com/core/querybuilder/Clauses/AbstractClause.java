package com.core.querybuilder.Clauses;

public abstract class AbstractClause {
    private String engine = null;
    private String component;

    public String getEngine() {
        return engine;
    }

    public void setEngine(String engine) {
        this.engine = engine;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public abstract AbstractClause clone();
}