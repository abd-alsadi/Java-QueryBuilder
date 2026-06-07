package com.core.querybuilder.Query;

public class Include {
    private String name;
    private Query query;
    private String foreignKey;
    private String localKey;
    private boolean isMany;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Query getQuery() {
        return query;
    }

    public void setQuery(Query query) {
        this.query = query;
    }

    public String getForeignKey() {
        return foreignKey;
    }

    public void setForeignKey(String foreignKey) {
        this.foreignKey = foreignKey;
    }

    public String getLocalKey() {
        return localKey;
    }

    public void setLocalKey(String localKey) {
        this.localKey = localKey;
    }

    public boolean isMany() {
        return isMany;
    }

    public void setMany(boolean many) {
        isMany = many;
    }

    public Include clone() {
        Include clone = new Include();
        clone.name = name;
        clone.query = query != null ? query.clone() : null;
        clone.foreignKey = foreignKey;
        clone.localKey = localKey;
        clone.isMany = isMany;
        return clone;
    }
}