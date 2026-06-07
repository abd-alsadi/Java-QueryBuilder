package com.core.querybuilder.Query;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.core.querybuilder.Clauses.AggregateClause;
import com.core.querybuilder.Clauses.LimitClause;
import com.core.querybuilder.Clauses.OffsetClause;
import com.core.querybuilder.Clauses.ColumnClause.AggregatedColumn;
import com.core.querybuilder.Clauses.ColumnClause.Column;
import com.core.querybuilder.Clauses.ColumnClause.QueryColumn;
import com.core.querybuilder.Clauses.ColumnClause.RawColumn;
import com.core.querybuilder.Clauses.Combine.Combine;
import com.core.querybuilder.Clauses.Combine.RawCombine;
import com.core.querybuilder.Clauses.ConditionClause.BasicCondition;
import com.core.querybuilder.Clauses.ConditionClause.BasicDateCondition;
import com.core.querybuilder.Clauses.ConditionClause.BasicStringCondition;
import com.core.querybuilder.Clauses.ConditionClause.BetweenCondition;
import com.core.querybuilder.Clauses.ConditionClause.BooleanCondition;
import com.core.querybuilder.Clauses.ConditionClause.ExistsCondition;
import com.core.querybuilder.Clauses.ConditionClause.InCondition;
import com.core.querybuilder.Clauses.ConditionClause.InQueryCondition;
import com.core.querybuilder.Clauses.ConditionClause.NestedCondition;
import com.core.querybuilder.Clauses.ConditionClause.NullCondition;
import com.core.querybuilder.Clauses.ConditionClause.QueryCondition;
import com.core.querybuilder.Clauses.ConditionClause.RawCondition;
import com.core.querybuilder.Clauses.ConditionClause.TwoColumnsCondition;
import com.core.querybuilder.Clauses.FromClause.AdHocTableFromClause;
import com.core.querybuilder.Clauses.FromClause.QueryFromClause;
import com.core.querybuilder.Clauses.FromClause.RawFromClause;
import com.core.querybuilder.Clauses.InsertClause.IncrementClause;
import com.core.querybuilder.Clauses.InsertClause.InsertClause;
import com.core.querybuilder.Clauses.InsertClause.InsertQueryClause;
import com.core.querybuilder.Clauses.JoinClause.BaseJoin;
import com.core.querybuilder.Clauses.OrderClause.OrderBy;
import com.core.querybuilder.Clauses.OrderClause.OrderByRandom;
import com.core.querybuilder.Clauses.OrderClause.RawOrderBy;

public class Query extends BaseQuery<Query> {
    private String comment;
    private boolean isDistinct = false;
    private String queryAlias;
    private String method = "select";
    private List<Include> includes = new ArrayList<>();
    private Map<String, Object> variables = new ConcurrentHashMap<>();

    public Query() {
        super();
    }

    public Query(String table) {
        this(table, null);
    }

    public Query(String table, String comment) {
        super();
        from(table);
        comment(comment);
    }

    public String getComment() {
        return comment == null ? "" : comment;
    }

    public boolean hasOffset(String engineCode) {
        return getOffset(engineCode) > 0;
    }

    public boolean hasLimit(String engineCode) {
        return getLimit(engineCode) > 0;
    }

    public long getOffset(String engineCode) {
        if (engineCode == null) {
            engineCode = engineScope;
        }
        OffsetClause offset = getOneComponent("offset");
        return offset != null ? offset.getOffset() : 0;
    }

    public int getLimit(String engineCode) {
        if (engineCode == null) {
            engineCode = engineScope;
        }
        LimitClause limit = this.getOneComponent("limit", engineCode);

        return limit != null ? limit.getLimit() : 0;
    }

    @Override
    public Query clone() {
        Query clone = super.clone();
        clone.parent = parent;
        clone.queryAlias = queryAlias;
        clone.isDistinct = isDistinct;
        clone.method = method;
        clone.includes = includes.stream().map(Include::clone).collect(Collectors.toList());
        clone.variables = new ConcurrentHashMap<>(variables);
        return clone;
    }

    public Query as(String alias) {
        this.queryAlias = alias;
        return this;
    }

    public String getQueryAlias() {
        return queryAlias;
    }

    public Query comment(String comment) {
        this.comment = comment;
        return this;
    }

    public Query forEngine(String engine, Function<Query, Query> fn) {
        engineScope = engine;
        Query result = fn.apply(this);
        engineScope = null;
        return result;
    }

    public Query with(Query query) {
        if (query.queryAlias == null || query.queryAlias.trim().isEmpty()) {
            throw new IllegalStateException("No Alias found for the CTE query");
        }
        Query cloned = query.clone();
        String alias = cloned.queryAlias.trim();
        cloned.queryAlias = null;
        QueryFromClause fromClause = new QueryFromClause();
        fromClause.setQuery(cloned);
        fromClause.setAlias(alias);
        return addComponent("cte", fromClause);
    }

    public Query with(Function<Query, Query> fn) {
        return with(fn.apply(new Query()));
    }

    public Query with(String alias, Query query) {
        return with(query.as(alias));
    }

    public Query with(String alias, Function<Query, Query> fn) {
        return with(alias, fn.apply(new Query()));
    }

    public Query with(String alias, List<String> columns, List<List<Object>> valuesCollection) {
        if (columns == null || columns.isEmpty() || valuesCollection == null || valuesCollection.isEmpty()) {
            throw new IllegalStateException("Columns and valuesCollection cannot be null or empty");
        }
        AdHocTableFromClause clause = new AdHocTableFromClause();
        clause.setAlias(alias);
        clause.setColumns(new ArrayList<>(columns));
        List<Object> allValues = new ArrayList<>();
        for (List<Object> values : valuesCollection) {
            if (columns.size() != values.size()) {
                throw new IllegalStateException("Columns count should be equal to each Values count");
            }
            allValues.addAll(values);
        }
        clause.setValues(allValues);
        return addComponent("cte", clause);
    }

    public Query withRaw(String alias, String sql, Object... bindings) {
        RawFromClause fromClause = new RawFromClause();
        fromClause.setAlias(alias);
        fromClause.setExpression(sql);
        fromClause.setBindings(bindings);
        return addComponent("cte", fromClause);
    }

    public Query limit(int value) {
        LimitClause clause = new LimitClause();
        clause.setLimit(value);
        return addOrReplaceComponent("limit", clause);
    }

    public Query offset(long value) {
        OffsetClause clause = new OffsetClause();
        clause.setOffset(value);
        return addOrReplaceComponent("offset", clause);
    }

    public Query offset(int value) {
        return offset((long) value);
    }

    public Query take(int limit) {
        return limit(limit);
    }

    public Query skip(int offset) {
        return offset(offset);
    }

    public Query forPage(int page, int perPage) {
        return skip((page - 1) * perPage).take(perPage);
    }

    public Query distinct() {
        isDistinct = true;
        return this;
    }

    public Query when(boolean condition, Function<Query, Query> whenTrue) {
        return when(condition, whenTrue, null);
    }

    public Query when(boolean condition, Function<Query, Query> whenTrue, Function<Query, Query> whenFalse) {
        if (condition && whenTrue != null) {
            return whenTrue.apply(this);
        }
        if (!condition && whenFalse != null) {
            return whenFalse.apply(this);
        }
        return this;
    }

    public Query whenNot(boolean condition, Function<Query, Query> callback) {
        if (!condition) {
            return callback.apply(this);
        }
        return this;
    }

    public Query orderBy(String... columns) {
        for (String column : columns) {
            OrderBy orderBy = new OrderBy();
            orderBy.setColumn(column);
            orderBy.setAscending(true);
            addComponent("order", orderBy);
        }
        return this;
    }

    public Query orderByDesc(String... columns) {
        for (String column : columns) {
            OrderBy orderBy = new OrderBy();
            orderBy.setColumn(column);
            orderBy.setAscending(false);
            addComponent("order", orderBy);
        }
        return this;
    }

    public Query orderByRaw(String expression, Object... bindings) {
        RawOrderBy orderBy = new RawOrderBy();
        orderBy.setExpression(expression);
        orderBy.setBindings(Helper.flatten(Arrays.asList(bindings)).toArray());
        return addComponent("order", orderBy);
    }

    public Query orderByRandom(String seed) {
        return addComponent("order", new OrderByRandom());
    }

    public Query groupBy(String... columns) {
        for (String column : columns) {
            Column col = new Column();
            col.setName(column);
            addComponent("group", col);
        }
        return this;
    }

    public Query groupByRaw(String expression, Object... bindings) {
        RawColumn col = new RawColumn();
        col.setExpression(expression);
        col.setBindings(bindings);
        addComponent("group", col);
        return this;
    }

    @Override
    public Query newQuery() {
        return new Query();
    }

    public Query include(String relationName, Query query, String foreignKey, String localKey, boolean isMany) {
        Include include = new Include();
        include.setName(relationName);
        include.setLocalKey(localKey);
        include.setForeignKey(foreignKey);
        include.setQuery(query);
        include.setMany(isMany);
        includes.add(include);
        return this;
    }

    public Query include(String relationName, Query query, String foreignKey, String localKey) {
        return include(relationName, query, foreignKey, localKey, false);
    }

    public Query includeMany(String relationName, Query query, String foreignKey, String localKey) {
        return include(relationName, query, foreignKey, localKey, true);
    }

    public Query define(String variable, Object value) {
        variables.put(variable, value);
        return this;
    }

    public Object findVariable(String variable) {
        if (variables.containsKey(variable)) {
            return variables.get(variable);
        }
        if (parent instanceof Query) {
            return ((Query) parent).findVariable(variable);
        }
        throw new RuntimeException("Variable '" + variable + "' not found");
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public boolean isDistinct() {
        return isDistinct;
    }

    public List<Include> getIncludes() {
        return includes;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }
  private Query join(Function<Join, Join> callback) {
        Join join = callback.apply(new Join().asInner());
        
        BaseJoin baseJoin = new BaseJoin();
        baseJoin.setJoin(join);
        
        return addComponent("join", baseJoin);
    }

 
    public Query join(String table, String first, String second, String op, String type) {
        return join(j -> j.joinWith(table)
                           .whereColumns(first, op, second)
                           .asType(type));
    }

    public Query join(String table, String first, String second, String op) {
        return join(table, first, second, op, "inner join");
    }

    public Query join(String table, String first, String second) {
        return join(table, first, second, "=", "inner join");
    }

    public Query join(String table, Function<Join, Join> callback, String type) {
        return join(j -> j.joinWith(table)
                           .where(callback)
                           .asType(type));
    }

    public Query join(String table, Function<Join, Join> callback) {
        return join(table, callback, "inner join");
    }

    public Query join(Query query, Function<Join, Join> onCallback, String type) {
        return join(j -> j.joinWith(query)
                           .where(onCallback)
                           .asType(type));
    }

    public Query join(Query query, Function<Join, Join> onCallback) {
        return join(query, onCallback, "inner join");
    }

    //region Left Join

    public Query leftJoin(String table, String first, String second, String op) {
        return join(table, first, second, op, "left join");
    }

    public Query leftJoin(String table, String first, String second) {
        return leftJoin(table, first, second, "=");
    }

    public Query leftJoin(String table, Function<Join, Join> callback) {
        return join(table, callback, "left join");
    }

    public Query leftJoin(Query query, Function<Join, Join> onCallback) {
        return join(query, onCallback, "left join");
    }

    //endregion

    //region Right Join

    public Query rightJoin(String table, String first, String second, String op) {
        return join(table, first, second, op, "right join");
    }

    public Query rightJoin(String table, String first, String second) {
        return rightJoin(table, first, second, "=");
    }

    public Query rightJoin(String table, Function<Join, Join> callback) {
        return join(table, callback, "right join");
    }

    public Query rightJoin(Query query, Function<Join, Join> onCallback) {
        return join(query, onCallback, "right join");
    }

    //endregion

    //region Cross Join

    public Query crossJoin(String table) {
        return join(j -> j.joinWith(table).asCross());
    }

    public Query crossJoin(Query query) {
        return join(j -> j.joinWith(query).asCross());
    }

    //endregion

    //region Full Outer Join

    public Query fullOuterJoin(String table, String first, String second, String op) {
        return join(table, first, second, op, "full outer join");
    }

    public Query fullOuterJoin(String table, String first, String second) {
        return fullOuterJoin(table, first, second, "=");
    }

    public Query fullOuterJoin(String table, Function<Join, Join> callback) {
        return join(table, callback, "full outer join");
    }

    public Query select(List<String> columns) {
        setMethod("select");
        List<String> expandedColumns = columns.stream()
                .flatMap(col -> Helper.expandExpression(col).stream())
                .collect(Collectors.toList());
        for (String column : expandedColumns) {
            Column col = new Column();
            col.setName(column);
            addComponent("select", col);
        }
        return this;
    }

    public Query select(String... columns) {
        return select(Arrays.asList(columns));
    }

    public Query selectRaw(String sql, Object[] bindings) {
        setMethod("select");
        RawColumn column = new RawColumn();
        column.setExpression(sql);
        column.setBindings(bindings);
        return addComponent("select", column);
    }

    public Query selectRaw(String sql) {
        setMethod("select");
        RawColumn column = new RawColumn();
        column.setExpression(sql);
        // column.setBindings(bindings);
        return addComponent("select", column);
    }

    public Query select(Query subQuery, String alias) {
        setMethod("select");
        QueryColumn column = new QueryColumn();
        column.setQuery(subQuery.clone().as(alias));
        return addComponent("select", column);
    }

    public Query select(Function<Query, Query> callback, String alias) {
        return select(callback.apply(newChild()), alias);
    }

    public Query selectAggregate(String aggregate, String column, Query filter) {
        setMethod("select");
        AggregatedColumn agg = new AggregatedColumn();
        Column col = new Column();
        col.setName(column);
        agg.setColumn(col);
        agg.setAggregate(aggregate);
        agg.setFilter(filter);
        return addComponent("select", agg);
    }

    public Query selectSum(String column, Query filter) {
        return selectAggregate("sum", column, filter);
    }

    public Query selectCount(String column, Query filter) {
        return selectAggregate("count", column, filter);
    }

    public Query asAggregate(String type, List<String> columns) {
        setMethod("aggregate");
        clearComponent("aggregate");
        AggregateClause clause = new AggregateClause();
        clause.setType(type);
        clause.setColumns(columns != null ? columns : Collections.emptyList());
        return addComponent("aggregate", clause);
    }

    public Query asAggregate(String type) {
        return asAggregate(type, null);
    }

    public Query asCount(List<String> columns) {
        List<String> cols = columns != null ? columns : Collections.emptyList();
        if (cols.isEmpty()) {
            cols = Collections.singletonList("*");
        }
        return asAggregate("count", cols);
    }

    public Query asCount() {
        return asCount(null);
    }

    public Query asAvg(String column) {
        return asAggregate("avg", Collections.singletonList(column));
    }

    public Query asSum(String column) {
        return asAggregate("sum", Collections.singletonList(column));
    }

    public Query asMax(String column) {
        return asAggregate("max", Collections.singletonList(column));
    }

    public Query asMin(String column) {
        return asAggregate("min", Collections.singletonList(column));
    }

      public Query combine(String operation, boolean all, Query query) {
        if (!"select".equals(this.method) || !"select".equals(query.method)) {
            throw new IllegalStateException("Only select queries can be combined.");
        }
        
        Combine combine = new Combine();
        combine.setQuery(query);
        combine.setOperation(operation);
        combine.setAll(all);
        
        return addComponent("combine", combine);
    }
    
    public Query combineRaw(String sql, Object... bindings) {
        if (!"select".equals(this.method)) {
            throw new IllegalStateException("Only select queries can be combined.");
        }
        
        RawCombine rawCombine = new RawCombine();
        rawCombine.setExpression(sql);
        rawCombine.setBindings(bindings);
        
        return addComponent("combine", rawCombine);
    }
    
    // Union methods
    public Query union(Query query, boolean all) {
        return combine("union", all, query);
    }
    
    public Query union(Query query) {
        return union(query, false);
    }
    
    public Query unionAll(Query query) {
        return union(query, true);
    }
    
    public Query union(Function<Query, Query> callback, boolean all) {
        Query query = callback.apply(new Query());
        return union(query, all);
    }
    
    public Query union(Function<Query, Query> callback) {
        return union(callback, false);
    }
    
    public Query unionAll(Function<Query, Query> callback) {
        return union(callback, true);
    }
    
    public Query unionRaw(String sql, Object... bindings) {
        return combineRaw(sql, bindings);
    }
    
    // Except methods
    public Query except(Query query, boolean all) {
        return combine("except", all, query);
    }
    
    public Query except(Query query) {
        return except(query, false);
    }
    
    public Query exceptAll(Query query) {
        return except(query, true);
    }
    
    public Query except(Function<Query, Query> callback, boolean all) {
        Query query = callback.apply(new Query());
        return except(query, all);
    }
    
    public Query except(Function<Query, Query> callback) {
        return except(callback, false);
    }
    
    public Query exceptAll(Function<Query, Query> callback) {
        return except(callback, true);
    }
    
    public Query exceptRaw(String sql, Object... bindings) {
        return combineRaw(sql, bindings);
    }
    
    // Intersect methods
    public Query intersect(Query query, boolean all) {
        return combine("intersect", all, query);
    }
    
    public Query intersect(Query query) {
        return intersect(query, false);
    }
    
    public Query intersectAll(Query query) {
        return intersect(query, true);
    }
    
    public Query intersect(Function<Query, Query> callback, boolean all) {
        Query query = callback.apply(new Query());
        return intersect(query, all);
    }
    
    public Query intersect(Function<Query, Query> callback) {
        return intersect(callback, false);
    }
    
    public Query intersectAll(Function<Query, Query> callback) {
        return intersect(callback, true);
    }
    
    public Query intersectRaw(String sql, Object... bindings) {
        return combineRaw(sql, bindings);
    }

     public Query asDelete(Query query) {
        query.setMethod("delete");
        return query;
    }



      public Query having(String column, String op, Object value) {
        // If the value is null, we will just assume the developer wants to add a
        // Having null clause to the query. So, we will allow a short-cut here
        if (value == null) {
            if (!"=".equals(op)) {
                return not().havingNull(column);
            }
            return havingNull(column);
        }

        BasicCondition condition = new BasicCondition();
        condition.setColumn(column);
        condition.setOperator(op);
        condition.setValue(value);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query havingNot(String column, String op, Object value) {
        return not().having(column, op, value);
    }

    public Query orHaving(String column, String op, Object value) {
        return or().having(column, op, value);
    }

    public Query orHavingNot(String column, String op, Object value) {
        return or().not().having(column, op, value);
    }

    public Query having(String column, Object value) {
        return having(column, "=", value);
    }

    public Query havingNot(String column, Object value) {
        return havingNot(column, "=", value);
    }

    public Query orHaving(String column, Object value) {
        return orHaving(column, "=", value);
    }

    public Query orHavingNot(String column, Object value) {
        return orHavingNot(column, "=", value);
    }

    // Anonymous object having
    public Query having(Object constraints) {
        Map<String, Object> dictionary = new HashMap<>();
        
        // Using reflection to get properties
        try {
            for (var field : constraints.getClass().getDeclaredFields()) {
                field.setAccessible(true);
                dictionary.put(field.getName(), field.get(constraints));
            }
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to access properties", e);
        }
        
        return having(dictionary);
    }

    public Query having(Map<String, Object> values) {
        Query query = this;
        boolean orFlag = getOr();
        boolean notFlag = getNot();

        for (var entry : values.entrySet()) {
            if (orFlag) {
                query = query.or();
            } else {
                query = query.and();
            }
            
            query = query.not(notFlag).having(entry.getKey(), entry.getValue());
        }

        return query;
    }

    public Query havingRaw(String sql, Object... bindings) {
        RawCondition condition = new RawCondition();
        condition.setExpression(sql);
        condition.setBindings(bindings);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query orHavingRaw(String sql, Object... bindings) {
        return or().havingRaw(sql, bindings);
    }

    // Nested Having clause
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public Query having(Function<Query, Query> callback) {
        Query query = callback.apply(newChild());
        
        NestedCondition condition = new NestedCondition();
        condition.setQuery(query);
        condition.setNot(notFlag);
        condition.setOr(orFlag);
        
        return addComponent("having", condition);
    }

    public Query havingNot(Function<Query, Query> callback) {
        return not().having(callback);
    }

    public Query orHaving(Function<Query, Query> callback) {
        return or().having(callback);
    }

    public Query orHavingNot(Function<Query, Query> callback) {
        return not().or().having(callback);
    }

    //endregion

    //region Column Comparison

    public Query havingColumns(String first, String op, String second) {
        TwoColumnsCondition condition = new TwoColumnsCondition();
        condition.setFirst(first);
        condition.setSecond(second);
        condition.setOperator(op);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query orHavingColumns(String first, String op, String second) {
        return or().havingColumns(first, op, second);
    }

    //endregion

    //region Null Conditions

    public Query havingNull(String column) {
        NullCondition condition = new NullCondition();
        condition.setColumn(column);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query havingNotNull(String column) {
        return not().havingNull(column);
    }

    public Query orHavingNull(String column) {
        return or().havingNull(column);
    }

    public Query orHavingNotNull(String column) {
        return or().not().havingNull(column);
    }

    //endregion

    //region Boolean Conditions

    public Query havingTrue(String column) {
        BooleanCondition condition = new BooleanCondition();
        condition.setColumn(column);
        condition.setValue(true);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query orHavingTrue(String column) {
        return or().havingTrue(column);
    }

    public Query havingFalse(String column) {
        BooleanCondition condition = new BooleanCondition();
        condition.setColumn(column);
        condition.setValue(false);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query orHavingFalse(String column) {
        return or().havingFalse(column);
    }

    //endregion

    //region String Conditions

    public Query havingLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("like");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query havingLike(String column, Object value) {
        return havingLike(column, value, false, null);
    }

    public Query havingNotLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().havingLike(column, value, caseSensitive, escapeCharacter);
    }

    public Query havingNotLike(String column, Object value) {
        return havingNotLike(column, value, false, null);
    }

    public Query orHavingLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().havingLike(column, value, caseSensitive, escapeCharacter);
    }

    public Query orHavingLike(String column, Object value) {
        return orHavingLike(column, value, false, null);
    }

    public Query orHavingNotLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().not().havingLike(column, value, caseSensitive, escapeCharacter);
    }

    public Query havingStarts(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("starts");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query havingStarts(String column, Object value) {
        return havingStarts(column, value, false, null);
    }

    public Query havingNotStarts(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().havingStarts(column, value, caseSensitive, escapeCharacter);
    }

    public Query orHavingStarts(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().havingStarts(column, value, caseSensitive, escapeCharacter);
    }

    public Query havingEnds(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("ends");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query havingEnds(String column, Object value) {
        return havingEnds(column, value, false, null);
    }

    public Query havingNotEnds(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().havingEnds(column, value, caseSensitive, escapeCharacter);
    }

    public Query orHavingEnds(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().havingEnds(column, value, caseSensitive, escapeCharacter);
    }

    public Query havingContains(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("contains");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query havingContains(String column, Object value) {
        return havingContains(column, value, false, null);
    }

    public Query havingNotContains(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().havingContains(column, value, caseSensitive, escapeCharacter);
    }

    public Query orHavingContains(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().havingContains(column, value, caseSensitive, escapeCharacter);
    }

    //endregion

    //region Between Conditions

    public <T> Query havingBetween(String column, T lower, T higher) {
        BetweenCondition<T> condition = new BetweenCondition<>();
        condition.setColumn(column);
        condition.setLower(lower);
        condition.setHigher(higher);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public <T> Query orHavingBetween(String column, T lower, T higher) {
        return or().havingBetween(column, lower, higher);
    }

    public <T> Query havingNotBetween(String column, T lower, T higher) {
        return not().havingBetween(column, lower, higher);
    }

    public <T> Query orHavingNotBetween(String column, T lower, T higher) {
        return or().not().havingBetween(column, lower, higher);
    }

    //endregion

    //region In Conditions

    public <T> Query havingIn(String column, Collection<T> values) {
        // If the developer has passed a string they most likely want a List<String>
        // since string is considered as List<Character>
        // if (values instanceof String) {
        //     String val = (String) values;
        //     InCondition<String> condition = new InCondition<>();
        //     condition.setColumn(column);
        //     condition.setOr(orFlag);
        //     condition.setNot(notFlag);
        //     condition.setValues(Collections.singletonList(val));
        //     return addComponent("having", condition);
        // }

        InCondition<T> condition = new InCondition<>();
        condition.setColumn(column);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        condition.setValues(values.stream().distinct().collect(Collectors.toList()));
        
        return addComponent("having", condition);
    }

    public <T> Query orHavingIn(String column, Collection<T> values) {
        return or().havingIn(column, values);
    }

    public <T> Query havingNotIn(String column, Collection<T> values) {
        return not().havingIn(column, values);
    }

    public <T> Query orHavingNotIn(String column, Collection<T> values) {
        return or().not().havingIn(column, values);
    }

    public Query havingIn(String column, Query query) {
        InQueryCondition condition = new InQueryCondition();
        condition.setColumn(column);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        condition.setQuery(query);
        
        return addComponent("having", condition);
    }

    public Query havingIn(String column, Function<Query, Query> callback) {
        Query query = callback.apply(new Query());
        return havingIn(column, query);
    }

    public Query orHavingIn(String column, Query query) {
        return or().havingIn(column, query);
    }

    public Query orHavingIn(String column, Function<Query, Query> callback) {
        return or().havingIn(column, callback);
    }

    public Query havingNotIn(String column, Query query) {
        return not().havingIn(column, query);
    }

    public Query havingNotIn(String column, Function<Query, Query> callback) {
        return not().havingIn(column, callback);
    }

    public Query orHavingNotIn(String column, Query query) {
        return or().not().havingIn(column, query);
    }

    public Query orHavingNotIn(String column, Function<Query, Query> callback) {
        return or().not().havingIn(column, callback);
    }

    //endregion

    //region Subquery Having

    public Query having(String column, String op, Function<Query, Query> callback) {
        Query query = callback.apply(newChild());
        return having(column, op, query);
    }

    @SuppressWarnings("rawtypes")
    public Query having(String column, String op, Query query) {
        QueryCondition condition = new QueryCondition();
        condition.setColumn(column);
        condition.setOperator(op);
        condition.setQuery(query);
        condition.setNot(notFlag);
        condition.setOr(orFlag);
        
        return addComponent("having", condition);
    }

    public Query orHaving(String column, String op, Query query) {
        return or().having(column, op, query);
    }

    public Query orHaving(String column, String op, Function<Query, Query> callback) {
        return or().having(column, op, callback);
    }

    //endregion

    //region Exists Conditions

    public Query havingExists(Query query) {
        if (!query.hasComponent("from")) {
            throw new IllegalArgumentException("From clause cannot be empty if used inside a havingExists condition");
        }

        // simplify the query as much as possible
        query = query.clone().clearComponent("select")
                .selectRaw("1")
                .limit(1);

        ExistsCondition condition = new ExistsCondition();
        condition.setQuery(query);
        condition.setNot(notFlag);
        condition.setOr(orFlag);
        
        return addComponent("having", condition);
    }

    public Query havingExists(Function<Query, Query> callback) {
        Query childQuery = new Query().setParent(this);
        return havingExists(callback.apply(childQuery));
    }

    public Query havingNotExists(Query query) {
        return not().havingExists(query);
    }

    public Query havingNotExists(Function<Query, Query> callback) {
        return not().havingExists(callback);
    }

    public Query orHavingExists(Query query) {
        return or().havingExists(query);
    }

    public Query orHavingExists(Function<Query, Query> callback) {
        return or().havingExists(callback);
    }

    public Query orHavingNotExists(Query query) {
        return or().not().havingExists(query);
    }

    public Query orHavingNotExists(Function<Query, Query> callback) {
        return or().not().havingExists(callback);
    }

    //endregion

    //region Date Conditions

    public Query havingDatePart(String part, String column, String op, Object value) {
        BasicDateCondition condition = new BasicDateCondition();
        condition.setOperator(op);
        condition.setColumn(column);
        condition.setValue(value);
        condition.setPart(part);
        condition.setOr(orFlag);
        condition.setNot(notFlag);
        
        return addComponent("having", condition);
    }

    public Query havingNotDatePart(String part, String column, String op, Object value) {
        return not().havingDatePart(part, column, op, value);
    }

    public Query orHavingDatePart(String part, String column, String op, Object value) {
        return or().havingDatePart(part, column, op, value);
    }

    public Query orHavingNotDatePart(String part, String column, String op, Object value) {
        return or().not().havingDatePart(part, column, op, value);
    }

    public Query havingDate(String column, String op, Object value) {
        return havingDatePart("date", column, op, value);
    }

    public Query havingNotDate(String column, String op, Object value) {
        return not().havingDate(column, op, value);
    }

    public Query orHavingDate(String column, String op, Object value) {
        return or().havingDate(column, op, value);
    }

    public Query orHavingNotDate(String column, String op, Object value) {
        return or().not().havingDate(column, op, value);
    }

    public Query havingTime(String column, String op, Object value) {
        return havingDatePart("time", column, op, value);
    }

    public Query havingNotTime(String column, String op, Object value) {
        return not().havingTime(column, op, value);
    }

    public Query orHavingTime(String column, String op, Object value) {
        return or().havingTime(column, op, value);
    }

    public Query orHavingNotTime(String column, String op, Object value) {
        return or().not().havingTime(column, op, value);
    }

    public Query havingDatePart(String part, String column, Object value) {
        return havingDatePart(part, column, "=", value);
    }

    public Query havingNotDatePart(String part, String column, Object value) {
        return havingNotDatePart(part, column, "=", value);
    }

    public Query orHavingDatePart(String part, String column, Object value) {
        return orHavingDatePart(part, column, "=", value);
    }

    public Query orHavingNotDatePart(String part, String column, Object value) {
        return orHavingNotDatePart(part, column, "=", value);
    }

    public Query havingDate(String column, Object value) {
        return havingDate(column, "=", value);
    }

    public Query havingNotDate(String column, Object value) {
        return havingNotDate(column, "=", value);
    }

    public Query orHavingDate(String column, Object value) {
        return orHavingDate(column, "=", value);
    }

    public Query orHavingNotDate(String column, Object value) {
        return orHavingNotDate(column, "=", value);
    }

    public Query havingTime(String column, Object value) {
        return havingTime(column, "=", value);
    }

    public Query havingNotTime(String column, Object value) {
        return havingNotTime(column, "=", value);
    }

    public Query orHavingTime(String column, Object value) {
        return orHavingTime(column, "=", value);
    }

    public Query orHavingNotTime(String column, Object value) {
        return orHavingNotTime(column, "=", value);
    }


    public Query asInsert(Object data, boolean returnId) {
        Map<String, Object> propertiesKeyValues = buildKeyValuePairsFromObject(data);
        return asInsert(propertiesKeyValues, returnId);
    }

    public Query asInsert(Object data) {
        return asInsert(data, false);
    }


    public Query asInsert(List<String> columns, List<Object> values) {
        List<String> columnsList = columns != null ? new ArrayList<>(columns) : null;
        List<Object> valuesList = values != null ? new ArrayList<>(values) : null;

        if ((columnsList == null || columnsList.isEmpty()) || 
            (valuesList == null || valuesList.isEmpty())) {
            throw new IllegalStateException("columns and values cannot be null or empty");
        }

        if (columnsList.size() != valuesList.size()) {
            throw new IllegalStateException("columns and values must have the same count");
        }

        method = "insert";

        InsertClause insertClause = new InsertClause();
        insertClause.setColumns(columnsList);
        insertClause.setValues(valuesList);
        insertClause.setReturnId(false);

        clearComponent("insert").addComponent("insert", insertClause);

        return this;
    }

    public Query asInsert(Map<String, Object> values, boolean returnId) {
        if (values == null || values.isEmpty()) {
            throw new IllegalStateException("values argument cannot be null or empty");
        }

        method = "insert";

        InsertClause insertClause = new InsertClause();
        insertClause.setColumns(new ArrayList<>(values.keySet()));
        insertClause.setValues(new ArrayList<>(values.values()));
        insertClause.setReturnId(returnId);

        clearComponent("insert").addComponent("insert", insertClause);

        return this;
    }

    public Query asInsert(Map<String, Object> values) {
        return asInsert(values, false);
    }

  
    public Query asInsertList(List<String> columns, List<List<Object>> rowsValues) {
        List<String> columnsList = columns != null ? new ArrayList<>(columns) : null;
        List<List<Object>> valuesCollectionList = rowsValues != null ? new ArrayList<>(rowsValues) : null;

        if ((columnsList == null || columnsList.isEmpty()) || 
            (valuesCollectionList == null || valuesCollectionList.isEmpty())) {
            throw new IllegalStateException("columns and rowsValues cannot be null or empty");
        }

        method = "insert";

        clearComponent("insert");

        for (List<Object> values : valuesCollectionList) {
            List<Object> valuesList = new ArrayList<>(values);
            if (columnsList.size() != valuesList.size()) {
                throw new IllegalStateException(
                    "columns count should be equal to each rowsValues entry count"
                );
            }

            InsertClause insertClause = new InsertClause();
            insertClause.setColumns(columnsList);
            insertClause.setValues(valuesList);
            insertClause.setReturnId(false);

            addComponent("insert", insertClause);
        }

        return this;
    }

    public Query asInsert(List<String> columns, Query query) {
        method = "insert";

        InsertQueryClause insertQueryClause = new InsertQueryClause();
        insertQueryClause.setColumns(new ArrayList<>(columns));
        insertQueryClause.setQuery(query.clone());

        clearComponent("insert").addComponent("insert", insertQueryClause);

        return this;
    }

    //endregion

      public Query asUpdate(Object data) {
        Map<String, Object> dictionary = buildKeyValuePairsFromObject(data, true);
        return asUpdate(dictionary);
    }

    public Query asUpdate(List<String> columns, List<Object> values) {
        if ((columns == null || columns.isEmpty()) || (values == null || values.isEmpty())) {
            throw new IllegalStateException("columns and values cannot be null or empty");
        }

        if (columns.size() != values.size()) {
            throw new IllegalStateException("columns count should be equal to values count");
        }

        method = "update";

        InsertClause insertClause = new InsertClause();
        insertClause.setColumns(new ArrayList<>(columns));
        insertClause.setValues(new ArrayList<>(values));

        clearComponent("update").addComponent("update", insertClause);

        return this;
    }

    public Query asUpdate(Map<String, Object> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalStateException("values cannot be null or empty");
        }

        method = "update";

        InsertClause insertClause = new InsertClause();
        insertClause.setColumns(new ArrayList<>(values.keySet()));
        insertClause.setValues(new ArrayList<>(values.values()));

        clearComponent("update").addComponent("update", insertClause);

        return this;
    }

    public Query asIncrement(String column, int value) {
        method = "update";
        
        IncrementClause incrementClause = new IncrementClause();
        incrementClause.setColumn(column);
        incrementClause.setValue(value);
        
        addOrReplaceComponent("update", incrementClause);
        
        return this;
    }

    public Query asIncrement(String column) {
        return asIncrement(column, 1);
    }

    public Query asDecrement(String column, int value) {
        return asIncrement(column, -value);
    }

    public Query asDecrement(String column) {
        return asDecrement(column, 1);
    }

    private Map<String, Object> buildKeyValuePairsFromObject(Object obj) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        if (obj == null) {
            return result;
        }

        try {
            // Using reflection to get all fields
            for (var field : obj.getClass().getDeclaredFields()) {
                field.setAccessible(true);
                Object value = field.get(obj);
                result.put(field.getName(), value);
            }
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to access object properties", e);
        }

        return result;
    }
     private Map<String, Object> buildKeyValuePairsFromObject(Object obj, boolean considerKeys) {
        Map<String, Object> result = new LinkedHashMap<>();
        
        if (obj == null) {
            return result;
        }

        try {
            for (var method : obj.getClass().getMethods()) {
                String methodName = method.getName();
                if (methodName.startsWith("get") && method.getParameterCount() == 0 
                    && !methodName.equals("getClass")) {
                    String propertyName = methodName.substring(3);
                    propertyName = Character.toLowerCase(propertyName.charAt(0)) + propertyName.substring(1);
                    Object value = method.invoke(obj);
                    
                    if (considerKeys && value == null) {
                        continue;
                    }
                    
                    result.put(propertyName, value);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to access object properties via getters", e);
        }

        return result;
    }
}
