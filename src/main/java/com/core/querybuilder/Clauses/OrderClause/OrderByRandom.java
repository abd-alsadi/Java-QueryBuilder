package com.core.querybuilder.Clauses.OrderClause;

import com.core.querybuilder.Clauses.AbstractClause;

public class OrderByRandom extends AbstractOrderBy {
    @Override
    public AbstractClause clone() {
        OrderByRandom clone = new OrderByRandom();
        clone.setEngine(getEngine());
        return clone;
    }
}