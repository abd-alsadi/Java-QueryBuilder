package com.core.querybuilder.Query;

import java.util.function.Function;
import java.util.stream.Collectors;

import com.core.querybuilder.Clauses.AbstractClause;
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
import com.core.querybuilder.Clauses.ConditionClause.SubQueryCondition;
import com.core.querybuilder.Clauses.ConditionClause.TwoColumnsCondition;
import com.core.querybuilder.Clauses.FromClause.FromClause;
import com.core.querybuilder.Clauses.FromClause.QueryFromClause;
import com.core.querybuilder.Clauses.FromClause.RawFromClause;

import java.lang.reflect.Field;
import java.util.*;

public abstract class BaseQuery<Q extends BaseQuery<Q>> extends AbstractQuery {
    
    protected List<AbstractClause> clauses = new ArrayList<>();
    protected boolean orFlag = false;
    protected boolean notFlag = false;
    protected String engineScope = null;
    
    public BaseQuery() {
    }
    
    @SuppressWarnings("unchecked")
    protected Q self() {
        return (Q) this;
    }
    
    public Q setEngineScope(String engine) {
        this.engineScope = engine;
        return self();
    }
    
    public String getEngineScope() {
        return engineScope;
    }
    
    public List<AbstractClause> getClauses() {
        return clauses;
    }
    
    public void setClauses(List<AbstractClause> clauses) {
        this.clauses = clauses;
    }
    
    public Q clone() {
        Q q = newQuery();
        q.clauses = this.clauses.stream()
            .map(AbstractClause::clone)
            .collect(Collectors.toList());
        return q;
    }
    
    public Q setParent(AbstractQuery parent) {
        if (this == parent) {
            throw new IllegalArgumentException("Cannot set the same AbstractQuery as a parent of itself");
        }
        this.parent = parent;
        return self();
    }
    
    public abstract Q newQuery();
    
    public Q newChild() {
        Q newQuery = newQuery();
        newQuery.setParent(self());
        newQuery.engineScope = this.engineScope;
        return newQuery;
    }
    
    public Q addComponent(String component, AbstractClause clause, String engineCode) {
        if (engineCode == null) {
            engineCode = engineScope;
        }
        clause.setEngine(engineCode);
        clause.setComponent(component);
        clauses.add(clause);
        return self();
    }
    
    public Q addComponent(String component, AbstractClause clause) {
        return addComponent(component, clause, null);
    }

    
    public Q addOrReplaceComponent(String component, AbstractClause clause, String engineCode) {
        if (engineCode == null) {
            engineCode = engineScope;
        }
        AbstractClause current = getComponents(component, engineCode).stream()
            .findFirst()
            .orElse(null);
        if (current != null) {
            clauses.remove(current);
        }
        return addComponent(component, clause, engineCode);
    }
    
    public Q addOrReplaceComponent(String component, AbstractClause clause) {
        return addOrReplaceComponent(component, clause, null);
    }
    
    @SuppressWarnings("unchecked")
    public <C extends AbstractClause> List<C> getComponents(String component, String engineCode) {
        if (engineCode == null) {
            engineCode = engineScope;
        }
        String finalEngineCode = engineCode;
        return clauses.stream()
            .filter(c -> component.equals(c.getComponent()))
            .filter(c -> finalEngineCode == null || c.getEngine() == null || finalEngineCode.equals(c.getEngine()))
            .map(c -> (C) c)
            .collect(Collectors.toList());
    }
    
    public <C extends AbstractClause> List<C> getComponents(String component) {
        return getComponents(component, null);
    }
    
    public <C extends AbstractClause> C getOneComponent(String component, String engineCode) {
        List<C> all = getComponents(component, engineCode);
        return all.stream()
            .filter(c -> engineCode != null && engineCode.equals(c.getEngine()))
            .findFirst()
            .orElse(all.stream().findFirst().orElse(null));
    }
    
    public <C extends AbstractClause> C getOneComponent(String component) {
        return getOneComponent(component, null);
    }
    
    public boolean hasComponent(String component, String engineCode) {
        return !getComponents(component, engineCode).isEmpty();
    }
    
    public boolean hasComponent(String component) {
        return hasComponent(component, null);
    }
    
    public Q clearComponent(String component, String engineCode) {
        if (engineCode == null) {
            engineCode = engineScope;
        }
        String finalEngineCode = engineCode;
        clauses = clauses.stream()
            .filter(c -> !(component.equals(c.getComponent()) && 
                (finalEngineCode == null || c.getEngine() == null || finalEngineCode.equals(c.getEngine()))))
            .collect(Collectors.toList());
        return self();
    }
    
    public Q clearComponent(String component) {
        return clearComponent(component, null);
    }
    
    protected Q and() {
        orFlag = false;
        return self();
    }
    
    public Q or() {
        orFlag = true;
        return self();
    }
    
    public Q not() {
        notFlag = true;
        return self();
    }
    
    public Q not(boolean flag) {
        notFlag = flag;
        return self();
    }
    
    protected boolean getOr() {
        boolean ret = orFlag;
        orFlag = false;
        return ret;
    }
    
    protected boolean getNot() {
        boolean ret = notFlag;
        notFlag = false;
        return ret;
    }
    
    // ==================== WHERE CLAUSES ====================
    
    /**
     * Add a basic where condition
     */
    public Q where(String column, String op, Object value) {
        // If the value is null, add a where null clause
        if (value == null) {
            return not(!"=".equals(op)).whereNull(column);
        }
        
        // Handle boolean values
        if (value instanceof Boolean) {
            boolean boolValue = (Boolean) value;
            if (!"=".equals(op)) {
                not();
            }
            return boolValue ? whereTrue(column) : whereFalse(column);
        }
        
        BasicCondition condition = new BasicCondition();
        condition.setColumn(column);
        condition.setOperator(op);
        condition.setValue(value);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where not condition
     */
    public Q whereNot(String column, String op, Object value) {
        return not().where(column, op, value);
    }
    
    /**
     * Add an or where condition
     */
    public Q orWhere(String column, String op, Object value) {
        return or().where(column, op, value);
    }
    
    /**
     * Add an or where not condition
     */
    public Q orWhereNot(String column, String op, Object value) {
        return or().not().where(column, op, value);
    }
    
    /**
     * Add a where equals condition
     */
    public Q where(String column, Object value) {
        return where(column, "=", value);
    }
    
    /**
     * Add a where not equals condition
     */
    public Q whereNot(String column, Object value) {
        return whereNot(column, "=", value);
    }
    
    /**
     * Add an or where equals condition
     */
    public Q orWhere(String column, Object value) {
        return orWhere(column, "=", value);
    }
    
    /**
     * Add an or where not equals condition
     */
    public Q orWhereNot(String column, Object value) {
        return orWhereNot(column, "=", value);
    }
    
    /**
     * Add where constraints from an object's properties
     */
    public Q where(Object constraints) {
        Map<String, Object> dictionary = new LinkedHashMap<>();
        
        // Use reflection to get all fields (properties)
        Field[] fields = constraints.getClass().getDeclaredFields();
        for (Field field : fields) {
            field.setAccessible(true);
            try {
                dictionary.put(field.getName(), field.get(constraints));
            } catch (IllegalAccessException e) {
                // Skip fields that can't be accessed
            }
        }
        
        return where(dictionary);
    }
    
    /**
     * Add where constraints from a map of key-value pairs
     */
    public Q where(Map<String, Object> values) {
        Q query = self();
        boolean savedOrFlag = getOr();
        boolean savedNotFlag = getNot();
        
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (savedOrFlag) {
                query = query.or();
            } else {
                query.and();
            }
            query = not(savedNotFlag).where(entry.getKey(), entry.getValue());
        }
        
        return query;
    }
    
    /**
     * Add a raw SQL where condition
     */
    public Q whereRaw(String sql, Object... bindings) {
        RawCondition condition = new RawCondition();
        condition.setExpression(sql);
        condition.setBindings(bindings);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add an or where raw SQL condition
     */
    public Q orWhereRaw(String sql, Object... bindings) {
        return or().whereRaw(sql, bindings);
    }
    
    /**
     * Add a nested where condition using a callback
     */
    public Q where(Function<Q, Q> callback) {
        Q query = callback.apply(newChild());
        
        // Omit empty queries
        if (query.getComponents("where").isEmpty()) {
            return self();
        }
        
        NestedCondition<Q> condition = new NestedCondition<>();
        condition.setQuery(query);
        condition.setNot(getNot());
        condition.setOr(getOr());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where not nested condition
     */
    public Q whereNot(Function<Q, Q> callback) {
        return not().where(callback);
    }
    
    /**
     * Add an or where nested condition
     */
    public Q orWhere(Function<Q, Q> callback) {
        return or().where(callback);
    }
    
    /**
     * Add an or where not nested condition
     */
    public Q orWhereNot(Function<Q, Q> callback) {
        return not().or().where(callback);
    }
    
    /**
     * Add a condition comparing two columns
     */
    public Q whereColumns(String first, String op, String second) {
        TwoColumnsCondition condition = new TwoColumnsCondition();
        condition.setFirst(first);
        condition.setSecond(second);
        condition.setOperator(op);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add an or where columns condition
     */
    public Q orWhereColumns(String first, String op, String second) {
        return or().whereColumns(first, op, second);
    }
    
    /**
     * Add a where null condition
     */
    public Q whereNull(String column) {
        NullCondition condition = new NullCondition();
        condition.setColumn(column);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where not null condition
     */
    public Q whereNotNull(String column) {
        return not().whereNull(column);
    }
    
    /**
     * Add an or where null condition
     */
    public Q orWhereNull(String column) {
        return or().whereNull(column);
    }
    
    /**
     * Add an or where not null condition
     */
    public Q orWhereNotNull(String column) {
        return or().not().whereNull(column);
    }
    
    /**
     * Add a where true condition
     */
    public Q whereTrue(String column) {
        BooleanCondition condition = new BooleanCondition();
        condition.setColumn(column);
        condition.setValue(true);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add an or where true condition
     */
    public Q orWhereTrue(String column) {
        return or().whereTrue(column);
    }
    
    /**
     * Add a where false condition
     */
    public Q whereFalse(String column) {
        BooleanCondition condition = new BooleanCondition();
        condition.setColumn(column);
        condition.setValue(false);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add an or where false condition
     */
    public Q orWhereFalse(String column) {
        return or().whereFalse(column);
    }
    
    /**
     * Add a where like condition
     */
    public Q whereLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("like");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    public Q whereLike(String column, Object value, boolean caseSensitive) {
        return whereLike(column,value,caseSensitive,null);
    }
    
    /**
     * Add a where like condition (case insensitive by default)
     */
    public Q whereLike(String column, Object value) {
        return whereLike(column, value, false, null);
    }
    
    /**
     * Add a where not like condition
     */
    public Q whereNotLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().whereLike(column, value, caseSensitive, escapeCharacter);
    }
     public Q whereNotLike(String column, Object value, boolean caseSensitive) {
        return whereNotLike(column, value, caseSensitive, null);
    }
    
    /**
     * Add an or where like condition
     */
    public Q orWhereLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().whereLike(column, value, caseSensitive, escapeCharacter);
    }
     public Q orWhereLike(String column, Object value, boolean caseSensitive) {
        return orWhereLike(column, value, caseSensitive, null);
    }
    
    /**
     * Add an or where not like condition
     */
    public Q orWhereNotLike(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().not().whereLike(column, value, caseSensitive, escapeCharacter);
    }
     public Q orWhereNotLike(String column, Object value, boolean caseSensitive) {
        return orWhereNotLike(column, value, caseSensitive, null);
    }
    /**
     * Add a where starts with condition
     */
    public Q whereStarts(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("starts");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
     public Q whereStarts(String column, Object value, boolean caseSensitive) {
        return whereStarts(column,value,caseSensitive,null);
    }
    /**
     * Add a where not starts with condition
     */
    public Q whereNotStarts(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().whereStarts(column, value, caseSensitive, escapeCharacter);
    }
     public Q whereNotStarts(String column, Object value, boolean caseSensitive) {
        return whereNotStarts(column, value, caseSensitive, null);
    }
    
    /**
     * Add an or where starts with condition
     */
    public Q orWhereStarts(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().whereStarts(column, value, caseSensitive, escapeCharacter);
    }
    public Q orWhereStarts(String column, Object value, boolean caseSensitive) {
        return orWhereStarts(column, value, caseSensitive, null);
    }
    /**
     * Add an or where not starts with condition
     */
    public Q orWhereNotStarts(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().not().whereStarts(column, value, caseSensitive, escapeCharacter);
    }
    public Q orWhereNotStarts(String column, Object value, boolean caseSensitive) {
        return orWhereNotStarts(column, value, caseSensitive, null);
    }
    /**
     * Add a where ends with condition
     */
    public Q whereEnds(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("ends");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    public Q whereEnds(String column, Object value, boolean caseSensitive) {
        return whereEnds(column,value,caseSensitive,null);
    }
    /**
     * Add a where not ends with condition
     */
    public Q whereNotEnds(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().whereEnds(column, value, caseSensitive, escapeCharacter);
    }
     public Q whereNotEnds(String column, Object value, boolean caseSensitive) {
        return whereNotEnds(column, value, caseSensitive, null);
    }
    /**
     * Add an or where ends with condition
     */
    public Q orWhereEnds(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().whereEnds(column, value, caseSensitive, escapeCharacter);
    }
     public Q orWhereEnds(String column, Object value, boolean caseSensitive) {
        return orWhereEnds(column, value, caseSensitive, null);
    }
    /**
     * Add an or where not ends with condition
     */
    public Q orWhereNotEnds(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().not().whereEnds(column, value, caseSensitive, escapeCharacter);
    }
    public Q orWhereNotEnds(String column, Object value, boolean caseSensitive) {
        return orWhereNotEnds(column, value, caseSensitive, null);
    }
    /**
     * Add a where contains condition
     */
    public Q whereContains(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        BasicStringCondition condition = new BasicStringCondition();
        condition.setOperator("contains");
        condition.setColumn(column);
        condition.setValue(value);
        condition.setCaseSensitive(caseSensitive);
        condition.setEscapeCharacter(escapeCharacter);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    public Q whereContains(String column, Object value, boolean caseSensitive) {
        return whereContains(column, value,caseSensitive,null);
    }
    /**
     * Add a where not contains condition
     */
    public Q whereNotContains(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return not().whereContains(column, value, caseSensitive, escapeCharacter);
    }
    public Q whereNotContains(String column, Object value, boolean caseSensitive) {
        return whereNotContains(column, value, caseSensitive, null);
    }
    /**
     * Add an or where contains condition
     */
    public Q orWhereContains(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().whereContains(column, value, caseSensitive, escapeCharacter);
    }
      public Q orWhereContains(String column, Object value, boolean caseSensitive) {
        return orWhereContains(column, value, caseSensitive, null);
    }
    /**
     * Add an or where not contains condition
     */
    public Q orWhereNotContains(String column, Object value, boolean caseSensitive, String escapeCharacter) {
        return or().not().whereContains(column, value, caseSensitive, escapeCharacter);
    }
     public Q orWhereNotContains(String column, Object value, boolean caseSensitive) {
        return orWhereNotContains(column, value, caseSensitive, null);
    }
    /**
     * Add a where between condition
     */
    public <T> Q whereBetween(String column, T lower, T higher) {
        BetweenCondition<T> condition = new BetweenCondition<>();
        condition.setColumn(column);
        condition.setLower(lower);
        condition.setHigher(higher);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add an or where between condition
     */
    public <T> Q orWhereBetween(String column, T lower, T higher) {
        return or().whereBetween(column, lower, higher);
    }
    
    /**
     * Add a where not between condition
     */
    public <T> Q whereNotBetween(String column, T lower, T higher) {
        return not().whereBetween(column, lower, higher);
    }
    
    /**
     * Add an or where not between condition
     */
    public <T> Q orWhereNotBetween(String column, T lower, T higher) {
        return or().not().whereBetween(column, lower, higher);
    }
    
    /**
     * Add a where in condition with a collection of values
     */
    public <T> Q whereIn(String column, Collection<T> values) {
        // If the values collection is empty, return as is
        if (values == null || values.isEmpty()) {
            return self();
        }
        
        // Handle string as special case (string is also a collection of chars)
        // if (values instanceof String) {
        //     @SuppressWarnings("unchecked")
        //     String val = (String) values;
        //     InCondition<String> condition = new InCondition<>();
        //     condition.setColumn(column);
        //     condition.setValues(Collections.singletonList(val));
        //     condition.setOr(getOr());
        //     condition.setNot(getNot());
        //     return addComponent("where", condition);
        // }
        
        InCondition<T> condition = new InCondition<>();
        condition.setColumn(column);
        condition.setValues(values.stream().distinct().collect(Collectors.toList()));
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where in condition with varargs
     */
    @SafeVarargs
    public final <T> Q whereIn(String column, T... values) {
        return whereIn(column, Arrays.asList(values));
    }
    
    /**
     * Add an or where in condition
     */
    public <T> Q orWhereIn(String column, Collection<T> values) {
        return or().whereIn(column, values);
    }
    
    /**
     * Add a where not in condition
     */
    public <T> Q whereNotIn(String column, Collection<T> values) {
        return not().whereIn(column, values);
    }
    
    /**
     * Add an or where not in condition
     */
    public <T> Q orWhereNotIn(String column, Collection<T> values) {
        return or().not().whereIn(column, values);
    }
    
    /**
     * Add a where in condition with a subquery
     */
    public Q whereIn(String column, Query query) {
        InQueryCondition condition = new InQueryCondition();
        condition.setColumn(column);
        condition.setQuery(query);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where in condition with a subquery callback
     */
    public Q whereIn(String column, Function<Query, Query> callback) {
        Query query = callback.apply(new Query().setParent(this));
        return whereIn(column, query);
    }
    
    /**
     * Add an or where in condition with a subquery
     */
    public Q orWhereIn(String column, Query query) {
        return or().whereIn(column, query);
    }
    
    /**
     * Add an or where in condition with a subquery callback
     */
    public Q orWhereIn(String column, Function<Query, Query> callback) {
        return or().whereIn(column, callback);
    }
    
    /**
     * Add a where not in condition with a subquery
     */
    public Q whereNotIn(String column, Query query) {
        return not().whereIn(column, query);
    }
    
    /**
     * Add a where not in condition with a subquery callback
     */
    public Q whereNotIn(String column, Function<Query, Query> callback) {
        return not().whereIn(column, callback);
    }
    
    /**
     * Add an or where not in condition with a subquery
     */
    public Q orWhereNotIn(String column, Query query) {
        return or().not().whereIn(column, query);
    }
    
    /**
     * Add an or where not in condition with a subquery callback
     */
    public Q orWhereNotIn(String column, Function<Query, Query> callback) {
        return or().not().whereIn(column, callback);
    }
    
    /**
     * Add a where condition comparing a column with a subquery result
     */
    public Q where(String column, String op, Function<Q, Q> callback) {
        Q query = callback.apply(newChild());
        return where(column, op, query);
    }
    
    /**
     * Add a where condition comparing a column with a subquery result
     */
    public Q where(String column, String op, Query query) {
        QueryCondition<Query> condition = new QueryCondition<>();
        condition.setColumn(column);
        condition.setOperator(op);
        condition.setQuery(query);
        condition.setNot(getNot());
        condition.setOr(getOr());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where subquery condition
     */
    public Q whereSub(Query query, Object value) {
        return whereSub(query, "=", value);
    }
    
    /**
     * Add a where subquery condition with operator
     */
    public Q whereSub(Query query, String op, Object value) {
        SubQueryCondition<Query> condition = new SubQueryCondition<>();
        condition.setValue(value);
        condition.setOperator(op);
        condition.setQuery(query);
        condition.setNot(getNot());
        condition.setOr(getOr());
        return addComponent("where", condition);
    }
    
    /**
     * Add an or where subquery condition
     */
    public Q orWhereSub(Query query, Object value) {
        return or().whereSub(query, value);
    }
    
    /**
     * Add an or where subquery condition with operator
     */
    public Q orWhereSub(Query query, String op, Object value) {
        return or().whereSub(query, op, value);
    }
    
    /**
     * Add an or where condition with subquery
     */
    public Q orWhere(String column, String op, Query query) {
        return or().where(column, op, query);
    }
    
    /**
     * Add an or where condition with subquery callback
     */
    public Q orWhere(String column, String op, Function<Query, Query> callback) {
        return or().where(column, op, callback);
    }
    
    /**
     * Add a where exists condition
     */
    public Q whereExists(Query query) {
        if (!query.hasComponent("from")) {
            throw new IllegalArgumentException("FromClause cannot be empty if used inside a whereExists condition");
        }
        ExistsCondition condition = new ExistsCondition();
        condition.setQuery(query);
        condition.setNot(getNot());
        condition.setOr(getOr());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where exists condition with callback
     */
    public Q whereExists(Function<Query, Query> callback) {
        Query childQuery = new Query().setParent(this);
        return whereExists(callback.apply(childQuery));
    }
    
    /**
     * Add a where not exists condition
     */
    public Q whereNotExists(Query query) {
        return not().whereExists(query);
    }
    
    /**
     * Add a where not exists condition with callback
     */
    public Q whereNotExists(Function<Query, Query> callback) {
        return not().whereExists(callback);
    }
    
    /**
     * Add an or where exists condition
     */
    public Q orWhereExists(Query query) {
        return or().whereExists(query);
    }
    
    /**
     * Add an or where exists condition with callback
     */
    public Q orWhereExists(Function<Query, Query> callback) {
        return or().whereExists(callback);
    }
    
    /**
     * Add an or where not exists condition
     */
    public Q orWhereNotExists(Query query) {
        return or().not().whereExists(query);
    }
    
    /**
     * Add an or where not exists condition with callback
     */
    public Q orWhereNotExists(Function<Query, Query> callback) {
        return or().not().whereExists(callback);
    }
    
    // ==================== DATE CONDITIONS ====================
    
    /**
     * Add a where date part condition
     */
    public Q whereDatePart(String part, String column, String op, Object value) {
        BasicDateCondition condition = new BasicDateCondition();
        condition.setOperator(op);
        condition.setColumn(column);
        condition.setValue(value);
        condition.setPart(part != null ? part.toLowerCase() : null);
        condition.setOr(getOr());
        condition.setNot(getNot());
        return addComponent("where", condition);
    }
    
    /**
     * Add a where not date part condition
     */
    public Q whereNotDatePart(String part, String column, String op, Object value) {
        return not().whereDatePart(part, column, op, value);
    }
    
    /**
     * Add an or where date part condition
     */
    public Q orWhereDatePart(String part, String column, String op, Object value) {
        return or().whereDatePart(part, column, op, value);
    }
    
    /**
     * Add an or where not date part condition
     */
    public Q orWhereNotDatePart(String part, String column, String op, Object value) {
        return or().not().whereDatePart(part, column, op, value);
    }
    
    /**
     * Add a where date condition (compares only date part)
     */
    public Q whereDate(String column, String op, Object value) {
        return whereDatePart("date", column, op, value);
    }
    
    /**
     * Add a where not date condition
     */
    public Q whereNotDate(String column, String op, Object value) {
        return not().whereDate(column, op, value);
    }
    
    /**
     * Add an or where date condition
     */
    public Q orWhereDate(String column, String op, Object value) {
        return or().whereDate(column, op, value);
    }
    
    /**
     * Add an or where not date condition
     */
    public Q orWhereNotDate(String column, String op, Object value) {
        return or().not().whereDate(column, op, value);
    }
    
    /**
     * Add a where time condition (compares only time part)
     */
    public Q whereTime(String column, String op, Object value) {
        return whereDatePart("time", column, op, value);
    }
    
    /**
     * Add a where not time condition
     */
    public Q whereNotTime(String column, String op, Object value) {
        return not().whereTime(column, op, value);
    }
    
    /**
     * Add an or where time condition
     */
    public Q orWhereTime(String column, String op, Object value) {
        return or().whereTime(column, op, value);
    }
    
    /**
     * Add an or where not time condition
     */
    public Q orWhereNotTime(String column, String op, Object value) {
        return or().not().whereTime(column, op, value);
    }
    
    /**
     * Add a where date part equals condition
     */
    public Q whereDatePart(String part, String column, Object value) {
        return whereDatePart(part, column, "=", value);
    }
    
    /**
     * Add a where not date part equals condition
     */
    public Q whereNotDatePart(String part, String column, Object value) {
        return whereNotDatePart(part, column, "=", value);
    }
    
    /**
     * Add an or where date part equals condition
     */
    public Q orWhereDatePart(String part, String column, Object value) {
        return orWhereDatePart(part, column, "=", value);
    }
    
    /**
     * Add an or where not date part equals condition
     */
    public Q orWhereNotDatePart(String part, String column, Object value) {
        return orWhereNotDatePart(part, column, "=", value);
    }
    
    /**
     * Add a where date equals condition
     */
    public Q whereDate(String column, Object value) {
        return whereDate(column, "=", value);
    }
    
    /**
     * Add a where not date equals condition
     */
    public Q whereNotDate(String column, Object value) {
        return whereNotDate(column, "=", value);
    }
    
    /**
     * Add an or where date equals condition
     */
    public Q orWhereDate(String column, Object value) {
        return orWhereDate(column, "=", value);
    }
    
    /**
     * Add an or where not date equals condition
     */
    public Q orWhereNotDate(String column, Object value) {
        return orWhereNotDate(column, "=", value);
    }
    
    /**
     * Add a where time equals condition
     */
    public Q whereTime(String column, Object value) {
        return whereTime(column, "=", value);
    }
    
    /**
     * Add a where not time equals condition
     */
    public Q whereNotTime(String column, Object value) {
        return whereNotTime(column, "=", value);
    }
    
    /**
     * Add an or where time equals condition
     */
    public Q orWhereTime(String column, Object value) {
        return orWhereTime(column, "=", value);
    }
    
    /**
     * Add an or where not time equals condition
     */
    public Q orWhereNotTime(String column, Object value) {
        return orWhereNotTime(column, "=", value);
    }
    
    // ==================== FROM CLAUSES ====================
    
    /**
     * Set the FROM table
     */
    public Q from(String table) {
        FromClause fromClause = new FromClause();
        fromClause.setTable(table);
        return addOrReplaceComponent("from", fromClause);
    }
    
    /**
     * Set the FROM subquery
     */
    public Q from(Query query, String alias) {
        Query cloned = query.clone();
        cloned.setParent(self());
        if (alias != null) {
            cloned.as(alias);
        }
        QueryFromClause fromClause = new QueryFromClause();
        fromClause.setQuery(cloned);
        return addOrReplaceComponent("from", fromClause);
    }
    
    /**
     * Set the FROM subquery
     */
    public Q from(Query query) {
        return from(query, null);
    }
    
    /**
     * Set the FROM subquery using a callback
     */
    public Q from(Function<Query, Query> callback, String alias) {
        Query query = new Query();
        query.setParent(self());
        return from(callback.apply(query), alias);
    }
    
    /**
     * Set the FROM using raw SQL
     */
    public Q fromRaw(String sql, Object... bindings) {
        RawFromClause fromClause = new RawFromClause();
        fromClause.setExpression(sql);
        fromClause.setBindings(bindings);
        return addOrReplaceComponent("from", fromClause);
    }
}