package com.core.querybuilder.Clauses.JoinClause;

import com.core.querybuilder.Clauses.AbstractClause;
import com.core.querybuilder.Query.Join;

public class BaseJoin extends AbstractJoin {
    private Join join;

    public Join getJoin() {
        return join;
    }

    public void setJoin(Join join) {
        this.join = join;
    }

    @Override
    public AbstractClause clone() {
        BaseJoin clone = new BaseJoin();
        clone.setEngine(getEngine());
        clone.setJoin(join != null ? join.clone() : null);
        clone.setComponent(getComponent());
        return clone;
    }
}

