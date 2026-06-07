package com.core.querybuilder.Clauses.FromClause;

import com.core.querybuilder.Clauses.AbstractClause;

public abstract class AbstractFrom extends AbstractClause {
    protected String alias;

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }
}

