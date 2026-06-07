package com.core.querybuilder.Query;

import java.util.function.Function;

import com.core.querybuilder.Clauses.ConditionClause.TwoColumnsCondition;

public class Join extends BaseQuery<Join> {
    private String type = "inner join";

    public Join() {
        super();
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type.toUpperCase();
    }

    @Override
    public Join clone() {
        Join clone = super.clone();
        clone.type = this.type;
        return clone;
    }

    public Join asType(String type) {
        setType(type);
        return this;
    }

    public Join joinWith(String table) {
        return from(table);
    }

    public Join joinWith(Query query) {
        return from(query);
    }

    public Join joinWith(Function<Query, Query> callback) {
        Query q = new Query();
        return from(callback.apply(q));
    }

    public Join asInner() {
        return asType("inner join");
    }

    public Join asOuter() {
        return asType("outer join");
    }

    public Join asLeft() {
        return asType("left join");
    }

    public Join asRight() {
        return asType("right join");
    }

    public Join asCross() {
        return asType("cross join");
    }

    public Join on(String first, String second) {
        return on(first, second, "=");
    }

    public Join on(String first, String second, String op) {
        TwoColumnsCondition condition = new TwoColumnsCondition();
        condition.setFirst(first);
        condition.setSecond(second);
        condition.setOperator(op);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }

    public Join orOn(String first, String second) {
        return orOn(first, second, "=");
    }

    public Join orOn(String first, String second, String op) {
        return or().on(first, second, op);
    }

    @Override
    public Join newQuery() {
        return new Join();
    }
}