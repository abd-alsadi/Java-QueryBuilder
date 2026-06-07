package com.core.querybuilder.Compilers;

import com.core.querybuilder.Clauses.*;
import com.core.querybuilder.Clauses.ColumnClause.*;
import com.core.querybuilder.Clauses.Combine.*;
import com.core.querybuilder.Clauses.ConditionClause.*;
import com.core.querybuilder.Clauses.FromClause.*;
import com.core.querybuilder.Clauses.InsertClause.*;
import com.core.querybuilder.Clauses.JoinClause.*;
import com.core.querybuilder.Clauses.OrderClause.*;
import com.core.querybuilder.Query.Helper;
import com.core.querybuilder.Query.Join;
import com.core.querybuilder.Query.Query;
import com.core.querybuilder.Query.SqlResult;
import com.core.querybuilder.Query.UnsafeLiteral;
import com.core.querybuilder.Query.Variable;

import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;

public abstract class Compiler {
    private ConditionsCompilerProvider _compileConditionMethodsProvider;
    protected String parameterPlaceholder = "?";
    protected String parameterPrefix = "@p";
    protected String openingIdentifier = "\"";
    protected String closingIdentifier = "\"";
    protected String columnAsKeyword = "AS ";
    protected String tableAsKeyword = "AS ";
    protected String lastId = "";
    protected String escapeCharacter = "\\";
    protected String singleInsertStartClause = "INSERT INTO";
    protected String multiInsertStartClause = "INSERT INTO";

    protected Compiler() {
        _compileConditionMethodsProvider = new ConditionsCompilerProvider(this);
    }

    protected final Set<String> operators = new HashSet<>(Arrays.asList(
            "=", "<", ">", "<=", ">=", "<>", "!=", "<=>",
            "like", "not like", "ilike", "not ilike",
            "like binary", "not like binary", "rlike", "not rlike",
            "regexp", "not regexp", "similar to", "not similar to"));

    protected final Set<String> userOperators = new HashSet<>();

    protected boolean supportsFilterClause = false;
    protected boolean omitSelectInsideExists = true;

    public abstract String getEngineCode();

    protected String getSingleRowDummyTableName() {
        return null;
    }

    protected Map<String, Object> generateNamedBindings(Object[] bindings) {
        List<Object> flattened = Helper.flatten(Arrays.asList(bindings));
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < flattened.size(); i++) {
            result.put(parameterPrefix + i, flattened.get(i));
        }
        return result;
    }

    protected SqlResult prepareResult(SqlResult ctx) {
        ctx.setNamedBindings(generateNamedBindings(ctx.getBindings().toArray()));
        String sql = Helper.replaceAll(ctx.getRawSql(), parameterPlaceholder, escapeCharacter,
                i -> parameterPrefix + i);
        ctx.setSql(sql);
        return ctx;
    }

    public Compiler whitelist(String... operators) {
        userOperators.addAll(Arrays.asList(operators));
        return this;
    }

    public SqlResult compile(Query query) {
        SqlResult ctx = compileRaw(query);
        return prepareResult(ctx);
    }

    protected SqlResult compileRaw(Query query) {
        Query cloned = query.clone();
        SqlResult ctx;
        String method = cloned.getMethod();
        if ("insert".equals(method)) {
            ctx = compileInsertQuery(cloned);
        } else if ("update".equals(method)) {
            ctx = compileUpdateQuery(cloned);
        } else if ("delete".equals(method)) {
            ctx = compileDeleteQuery(cloned);
        } else {
            if ("aggregate".equals(method)) {
                cloned.clearComponent("limit").clearComponent("order").clearComponent("group");
                cloned = transformAggregateQuery(cloned);
            }
            ctx = compileSelectQuery(cloned);
        }
        if (cloned.hasComponent("cte")) {
            ctx = compileCteQuery(ctx, cloned);
        }
        ctx.setRawSql(Helper.expandParameters(ctx.getRawSql(), parameterPlaceholder, escapeCharacter,
                ctx.getBindings().toArray()));
        return ctx;
    }

    protected SqlResult compileAdHocQuery(AdHocTableFromClause adHoc) {
        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);

        String row = "SELECT " + String.join(", ",
                adHoc.getColumns().stream()
                        .map(col -> parameterPlaceholder + " AS " + wrap(col))
                        .collect(Collectors.toList()));

        String fromTable = getSingleRowDummyTableName();

        if (fromTable != null) {
            row += " FROM " + fromTable;
        }

        String rows = String.join(" UNION ALL ",
                Collections.nCopies(adHoc.getValues().size() / adHoc.getColumns().size(), row));

        ctx.setRawSql(rows);
        ctx.setBindings(adHoc.getValues());

        return ctx;
    }

    protected Query transformAggregateQuery(Query query) {
        AggregateClause clause = query.getOneComponent("aggregate");
        if (clause.getColumns().size() == 1 && !query.isDistinct()) {
            return query;
        }
        if (query.isDistinct()) {
            query.clearComponent("aggregate");
            query.clearComponent("select");
            query.select(clause.getColumns().toArray(new String[0]));
        } else {
            for (String column : clause.getColumns()) {
                query.whereNotNull(column);
            }
        }
        AggregateClause outerClause = new AggregateClause();
        outerClause.setColumns(Collections.singletonList("*"));
        outerClause.setType(clause.getType());
        return new Query().addComponent("aggregate", outerClause)
                .from(query, clause.getType() + "Query");
    }

    protected SqlResult compileSelectQuery(Query query) {
        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);
        ctx.setQuery(query.clone());
        List<String> parts = new ArrayList<>();
        addIfNotNull(parts, compileColumns(ctx));
        addIfNotNull(parts, compileFrom(ctx));
        addIfNotNull(parts, compileJoins(ctx));
        addIfNotNull(parts, compileWheres(ctx));
        addIfNotNull(parts, compileGroups(ctx));
        addIfNotNull(parts, compileHaving(ctx));
        addIfNotNull(parts, compileOrders(ctx));
        addIfNotNull(parts, compileLimit(ctx));
        addIfNotNull(parts, compileUnion(ctx));
        ctx.setRawSql(String.join(" ", parts));
        return ctx;
    }

    protected void addIfNotNull(List<String> list, String value) {
        if (value != null && !value.isEmpty()) {
            list.add(value);
        }
    }

    // protected abstract SqlResult compileInsertQuery(Query query);

    // protected abstract SqlResult compileUpdateQuery(Query query);

    // protected abstract SqlResult compileDeleteQuery(Query query);

    protected SqlResult compileDeleteQuery(Query query) {
        String engineCode = getEngineCode();
        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);
        ctx.setQuery(query);

        if (!ctx.getQuery().hasComponent("from", getEngineCode())) {
            throw new IllegalStateException("No table set to delete");
        }

        AbstractFrom fromClause = ctx.getQuery().getOneComponent("from", engineCode);

        String table = null;

        if (fromClause instanceof FromClause) {
            FromClause fromClauseCast = (FromClause) fromClause;
            table = wrap(fromClauseCast.getTable());
        }

        if (fromClause instanceof RawFromClause) {
            RawFromClause rawFromClause = (RawFromClause) fromClause;
            table = wrapIdentifiers(rawFromClause.getExpression());
            ctx.getBindings().addAll(Arrays.asList(rawFromClause.getBindings()));
        }

        if (table == null) {
            throw new IllegalStateException("Invalid table expression");
        }

        String joins = compileJoins(ctx);
        String where = compileWheres(ctx);

        if (where != null && !where.isEmpty()) {
            where = " " + where;
        }

        if (joins == null || joins.isEmpty()) {
            ctx.setRawSql("DELETE FROM " + table + where);
        } else {
            // check if we have alias
            if (fromClause instanceof FromClause &&
                    ((FromClause) fromClause).getAlias() != null &&
                    !((FromClause) fromClause).getAlias().isEmpty()) {
                ctx.setRawSql("DELETE " + wrap(((FromClause) fromClause).getAlias()) +
                        " FROM " + table + " " + joins + where);
            } else {
                ctx.setRawSql("DELETE " + table + " FROM " + table + " " + joins + where);
            }
        }

        return ctx;
    }

    protected SqlResult compileUpdateQuery(Query query) {
        String engineCode = getEngineCode();
        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);
        ctx.setQuery(query);

        if (!ctx.getQuery().hasComponent("from", engineCode)) {
            throw new IllegalStateException("No table set to update");
        }

        AbstractFrom fromClause = ctx.getQuery().getOneComponent("from", engineCode);

        String table = null;

        if (fromClause instanceof FromClause) {
            FromClause fromClauseCast = (FromClause) fromClause;
            table = wrap(fromClauseCast.getTable());
        }

        if (fromClause instanceof RawFromClause) {
            RawFromClause rawFromClause = (RawFromClause) fromClause;
            table = wrapIdentifiers(rawFromClause.getExpression());
            ctx.getBindings().addAll(Arrays.asList(rawFromClause.getBindings()));
        }

        if (table == null) {
            throw new IllegalStateException("Invalid table expression");
        }

        // check for increment statements
        Object clause = ctx.getQuery().getOneComponent("update", engineCode);
        String wheres;

        if (clause != null && clause instanceof IncrementClause) {
            IncrementClause increment = (IncrementClause) clause;
            String column = wrap(increment.getColumn());
            String value = parameter(ctx, Math.abs(increment.getValue()));
            String sign = increment.getValue() >= 0 ? "+" : "-";

            wheres = compileWheres(ctx);

            if (wheres != null && !wheres.isEmpty()) {
                wheres = " " + wheres;
            }

            ctx.setRawSql("UPDATE " + table + " SET " + column + " = " + column +
                    " " + sign + " " + value + wheres);

            return ctx;
        }

        InsertClause toUpdate = ctx.getQuery().getOneComponent("update", engineCode);
        List<String> parts = new ArrayList<>();

        for (int i = 0; i < toUpdate.getColumns().size(); i++) {
            parts.add(wrap(toUpdate.getColumns().get(i)) + " = " + parameter(ctx, toUpdate.getValues().get(i)));
        }

        String sets = String.join(", ", parts);

        wheres = compileWheres(ctx);

        if (wheres != null && !wheres.isEmpty()) {
            wheres = " " + wheres;
        }

        ctx.setRawSql("UPDATE " + table + " SET " + sets + wheres);

        return ctx;
    }

    protected SqlResult compileInsertQuery(Query query) {
        String engineCode = getEngineCode();
        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);
        ctx.setQuery(query);

        if (!ctx.getQuery().hasComponent("from", engineCode)) {
            throw new IllegalStateException("No table set to insert");
        }

        AbstractFrom fromClause = ctx.getQuery().getOneComponent("from", engineCode);
        if (fromClause == null) {
            throw new IllegalStateException("Invalid table expression");
        }

        String table = null;
        if (fromClause instanceof FromClause) {
            FromClause fromClauseCast = (FromClause) fromClause;
            table = wrap(fromClauseCast.getTable());
        }
        if (fromClause instanceof RawFromClause) {
            RawFromClause rawFromClause = (RawFromClause) fromClause;
            table = wrapIdentifiers(rawFromClause.getExpression());
            ctx.getBindings().addAll(Arrays.asList(rawFromClause.getBindings()));
        }

        if (table == null) {
            throw new IllegalStateException("Invalid table expression");
        }

        List<AbstractInsertClause> inserts = ctx.getQuery().getComponents("insert",
                engineCode);
        if (inserts.get(0) instanceof InsertQueryClause) {
            return compileInsertQueryClause(ctx, table, (InsertQueryClause) inserts.get(0));
        } else {
            List<InsertClause> insertClauses = new ArrayList<>();
            for (AbstractInsertClause clause : inserts) {
                insertClauses.add((InsertClause) clause);
            }
            return compileValueInsertClauses(ctx, table, insertClauses);
        }
    }

    protected SqlResult compileInsertQueryClause(
            SqlResult ctx, String table, InsertQueryClause clause) {

        String columns = getInsertColumnsList(clause.getColumns());

        SqlResult subCtx = compileSelectQuery(clause.getQuery());
        ctx.getBindings().addAll(subCtx.getBindings());

        ctx.setRawSql(singleInsertStartClause + " " + table + columns + " " + subCtx.getRawSql());

        return ctx;
    }

    protected SqlResult compileValueInsertClauses(
            SqlResult ctx, String table, List<InsertClause> insertClauses) {

        boolean isMultiValueInsert = insertClauses.size() > 1;

        String insertInto = isMultiValueInsert ? multiInsertStartClause : singleInsertStartClause;

        InsertClause firstInsert = insertClauses.get(0);
        String columns = getInsertColumnsList(firstInsert.getColumns());
        String values = String.join(", ", parameterize(ctx, firstInsert.getValues()));

        ctx.setRawSql(insertInto + " " + table + columns + " VALUES (" + values + ")");

        if (isMultiValueInsert) {
            return compileRemainingInsertClauses(ctx, table, insertClauses);
        }

        if (firstInsert.isReturnId() && lastId != null && !lastId.isEmpty()) {
            ctx.setRawSql(ctx.getRawSql() + ";" + lastId);
        }

        return ctx;
    }

    protected SqlResult compileRemainingInsertClauses(SqlResult ctx, String table, List<InsertClause> inserts) {
        for (int i = 1; i < inserts.size(); i++) {
            InsertClause insert = inserts.get(i);
            String values = String.join(", ", parameterize(ctx, insert.getValues()));
            ctx.setRawSql(ctx.getRawSql() + ", (" + values + ")");
        }
        return ctx;
    }

    protected String getInsertColumnsList(List<String> columnList) {
        String columns = "";
        if (!columnList.isEmpty()) {
            columns = " (" + String.join(", ", wrapArray(columnList)) + ")";
        }
        return columns;
    }

    public List<String> wrapArray(List<String> values) {
        return values.stream()
                .map(x -> wrap(x))
                .collect(Collectors.toList());
    }

    
    protected String compileColumns(SqlResult ctx) {
        if (ctx.getQuery().hasComponent("aggregate")) {
            AggregateClause aggregate = ctx.getQuery().getOneComponent("aggregate");
            List<String> aggColumns = aggregate.getColumns().stream()
                    .map(col -> compileColumn(ctx, new Column(col)))
                    .collect(Collectors.toList());
            if (aggColumns.size() == 1) {
                String sql = String.join(", ", aggColumns);
                if (ctx.getQuery().isDistinct()) {
                    sql = "DISTINCT " + sql;
                }
                return "SELECT " + aggregate.getType().toUpperCase() + "(" + sql +
                        ") " + columnAsKeyword + wrapValue(aggregate.getType());
            }
            return "SELECT 1";
        }
        List<AbstractColumn> columns = ctx.getQuery().getComponents("select");
        List<String> selectColumns = columns.stream()
                .map(col -> compileColumn(ctx, col))
                .collect(Collectors.toList());
        String distinct = ctx.getQuery().isDistinct() ? "DISTINCT " : "";
        String select = selectColumns.isEmpty() ? "*" : String.join(", ", selectColumns);
        return "SELECT " + distinct + select;
    }

    protected String compileColumn(SqlResult ctx, AbstractColumn column) {
        if (column instanceof RawColumn) {
            RawColumn raw = (RawColumn) column;
            ctx.getBindings().addAll(Arrays.asList(raw.getBindings()));
            return wrapIdentifiers(raw.getExpression());
        }
        if (column instanceof QueryColumn) {
            QueryColumn qc = (QueryColumn) column;
            String alias = "";
            if (qc.getQuery().getQueryAlias() != null && !qc.getQuery().getQueryAlias().isEmpty()) {
                alias = " " + columnAsKeyword + wrapValue(qc.getQuery().getQueryAlias());
            }
            SqlResult subCtx = compileSelectQuery(qc.getQuery());
            ctx.getBindings().addAll(subCtx.getBindings());
            return "(" + subCtx.getRawSql() + ")" + alias;
        }
        if (column instanceof AggregatedColumn) {
            // Simplified - handle aggregated column
            return wrap(((Column) ((AggregatedColumn) column).getColumn()).getName());
        }
        return wrap(((Column) column).getName());
    }

    protected String compileFrom(SqlResult ctx) {
        if (ctx.getQuery().hasComponent("from")) {
            AbstractFrom from = ctx.getQuery().getOneComponent("from");
            return "FROM " + compileTableExpression(ctx, from);
        }
        return null;
    }

    protected String compileTableExpression(SqlResult ctx, AbstractFrom from) {
        if (from instanceof RawFromClause) {
            RawFromClause raw = (RawFromClause) from;
            ctx.getBindings().addAll(Arrays.asList(raw.getBindings()));
            return wrapIdentifiers(raw.getExpression());
        }
        if (from instanceof QueryFromClause) {
            QueryFromClause qfc = (QueryFromClause) from;
            Query subQuery = qfc.getQuery();
            String alias = subQuery.getQueryAlias();
            String aliasPart = (alias != null && !alias.isEmpty()) ? " " + tableAsKeyword + wrapValue(alias) : "";
            SqlResult subCtx = compileSelectQuery(subQuery);
            ctx.getBindings().addAll(subCtx.getBindings());
            return "(" + subCtx.getRawSql() + ")" + aliasPart;
        }
        if (from instanceof FromClause) {
            return wrap(((FromClause) from).getTable());
        }
        throw new RuntimeException("Invalid from clause type");
    }

    protected String compileJoins(SqlResult ctx) {
        if (!ctx.getQuery().hasComponent("join")) {
            return null;
        }
        List<BaseJoin> joins = ctx.getQuery().getComponents("join");
        return "\n" + joins.stream()
                .map(j -> compileJoin(ctx, j.getJoin()))
                .collect(Collectors.joining("\n"));
    }

    protected String compileJoin(SqlResult ctx, Join join) {
        AbstractFrom from = join.getOneComponent("from");
        List<AbstractCondition> conditions = join.getComponents("where");
        String joinTable = compileTableExpression(ctx, from);
        String constraints = compileConditions(ctx, conditions);
        String onClause = conditions.isEmpty() ? "" : " ON " + constraints;
        return join.getType() + " " + joinTable + onClause;
    }

    protected String compileConditions(SqlResult ctx, List<AbstractCondition> conditions) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < conditions.size(); i++) {
            String compiled = compileCondition(ctx, conditions.get(i));
            if (compiled == null || compiled.isEmpty())
                continue;
            String boolOp = i == 0 ? "" : (conditions.get(i).isOr() ? "OR " : "AND ");
            result.add(boolOp + compiled);
        }
        return String.join(" ", result);
    }

     protected String compileCondition(SqlResult ctx, AbstractCondition clause) {
        Class<?> clauseType = clause.getClass();
        
        // Get the simple class name (e.g., "BasicCondition", "NullCondition")
        String name = clauseType.getSimpleName();
        
        // Remove "Condition" suffix if present
        if (name.endsWith("Condition")) {
            name = name.substring(0, name.indexOf("Condition"));
        }
        
        // Build method name (e.g., "compileBasicCondition", "compileNullCondition")
        String methodName = "compile" + name + "Condition";
        
        try {
            // Find the method in the current class
            Method method = findCompilerMethodInfo(clauseType, methodName);
            
            // Invoke the method
            Object result = method.invoke(this, ctx, clause);
            
            return (String) result;
        } catch (Exception e) {
            throw new RuntimeException("Failed to invoke '" + methodName + "'", e);
        }
    }
     
    protected String compileWheres(SqlResult ctx) {
        List<AbstractCondition> conditions = ctx.getQuery().getComponents("where");
        if (conditions.isEmpty())
            return null;
        String sql = compileConditions(ctx, conditions).trim();
        return sql.isEmpty() ? null : "WHERE " + sql;
    }

    protected String compileGroups(SqlResult ctx) {
        if (!ctx.getQuery().hasComponent("group"))
            return null;
        List<AbstractColumn> columns = ctx.getQuery().getComponents("group");
        String cols = columns.stream()
                .map(c -> compileColumn(ctx, c))
                .collect(Collectors.joining(", "));
        return "GROUP BY " + cols;
    }

    protected String compileHaving(SqlResult ctx) {
        if (!ctx.getQuery().hasComponent("having"))
            return null;
        List<AbstractCondition> having = ctx.getQuery().getComponents("having");
        List<String> sql = new ArrayList<>();
        for (int i = 0; i < having.size(); i++) {
            String compiled = compileCondition(ctx, having.get(i));
            if (compiled != null && !compiled.isEmpty()) {
                String boolOp = i > 0 ? (having.get(i).isOr() ? "OR " : "AND ") : "";
                sql.add(boolOp + compiled);
            }
        }
        return "HAVING " + String.join(" ", sql);
    }

    protected String compileOrders(SqlResult ctx) {
        if (!ctx.getQuery().hasComponent("order"))
            return null;
        List<AbstractOrderBy> orders = ctx.getQuery().getComponents("order");
        String cols = orders.stream()
                .map(o -> {
                    if (o instanceof RawOrderBy) {
                        RawOrderBy raw = (RawOrderBy) o;
                        ctx.getBindings().addAll(Arrays.asList(raw.getBindings()));
                        return wrapIdentifiers(raw.getExpression());
                    }
                    OrderBy ob = (OrderBy) o;
                    String direction = ob.isAscending() ? "" : " DESC";
                    return wrap(ob.getColumn()) + direction;
                })
                .collect(Collectors.joining(", "));
        return "ORDER BY " + cols;
    }

    public String compileLimit(SqlResult ctx) {
        String engineCode = getEngineCode();
        Query q = ctx.getQuery();
        int limit = q.getLimit(engineCode);
        long offset = q.getOffset(engineCode);
        if (limit == 0 && offset == 0)
            return null;
        if (offset == 0) {
            ctx.getBindings().add(limit);
            return "LIMIT " + parameterPlaceholder;
        }
        if (limit == 0) {
            ctx.getBindings().add(offset);
            return "OFFSET " + parameterPlaceholder;
        }
        ctx.getBindings().add(limit);
        ctx.getBindings().add(offset);
        return "LIMIT " + parameterPlaceholder + " OFFSET " + parameterPlaceholder;
    }

    protected String compileUnion(SqlResult ctx) {
        if (!ctx.getQuery().hasComponent("combine"))
            return null;
        List<AbstractCombine> clauses = ctx.getQuery().getComponents("combine");
        List<String> combined = new ArrayList<>();
        for (AbstractCombine clause : clauses) {
            if (clause instanceof Combine) {
                Combine c = (Combine) clause;
                String op = c.getOperation().toUpperCase() + " " + (c.isAll() ? "ALL " : "");
                SqlResult subCtx = compileSelectQuery(c.getQuery());
                ctx.getBindings().addAll(subCtx.getBindings());
                combined.add(op + subCtx.getRawSql());
            }
        }
        return String.join(" ", combined);
    }

    protected String compileFilterConditions(SqlResult ctx, AggregatedColumn aggregatedColumn) {
        if (aggregatedColumn.getFilter() == null) {
            return null;
        }

        List<AbstractCondition> wheres = aggregatedColumn.getFilter().getComponents( "where");

        return compileConditions(ctx, wheres);
    }

    

    protected SqlResult onBeforeSelect(SqlResult ctx) {
        return ctx;
    }

    protected SqlResult compileCteQuery(SqlResult ctx, Query query) {
        CteFinder finder = new CteFinder(query, getEngineCode());
        List<AbstractFrom> ctes = finder.find();
        StringBuilder rawSql = new StringBuilder("WITH ");
        List<Object> cteBindings = new ArrayList<>();
        for (AbstractFrom cte : ctes) {
            SqlResult cteCtx = compileCte(cte);
            cteBindings.addAll(cteCtx.getBindings());
            rawSql.append(cteCtx.getRawSql().trim()).append(",\n");
        }
        if (rawSql.length() >= 2) {
            rawSql.setLength(rawSql.length() - 2);
        }
        rawSql.append("\n").append(ctx.getRawSql());
        ctx.getBindings().addAll(0, cteBindings);
        ctx.setRawSql(rawSql.toString());
        return ctx;
    }

    protected SqlResult compileCte(AbstractFrom cte) {
        SqlResult ctx = new SqlResult(parameterPlaceholder, escapeCharacter);
        if (cte instanceof RawFromClause) {
            RawFromClause raw = (RawFromClause) cte;
            ctx.getBindings().addAll(Arrays.asList(raw.getBindings()));
            ctx.setRawSql(wrapValue(raw.getAlias()) + " AS (" + wrapIdentifiers(raw.getExpression()) + ")");
        } else if (cte instanceof QueryFromClause) {
            QueryFromClause qfc = (QueryFromClause) cte;
            SqlResult subCtx = compileSelectQuery(qfc.getQuery());
            ctx.getBindings().addAll(subCtx.getBindings());
            ctx.setRawSql(wrapValue(qfc.getAlias()) + " AS (" + subCtx.getRawSql() + ")");
        }
        return ctx;
    }

    protected String checkOperator(String op) {
        String lower = op.toLowerCase();
        boolean valid = operators.contains(lower) || userOperators.contains(lower);
        if (!valid) {
            throw new IllegalStateException("The operator '" + op + "' cannot be used. Please whitelist it first.");
        }
        return lower;
    }

    public String wrap(String value) {
        String lower = value.toLowerCase();
        if (lower.contains(" as ")) {
            int idx = lower.lastIndexOf(" as ");
            String before = value.substring(0, idx);
            String after = value.substring(idx + 4);
            return wrap(before) + " " + columnAsKeyword + wrapValue(after);
        }
        if (value.contains(".")) {
            return Arrays.stream(value.split("\\."))
                    .map(this::wrapValue)
                    .collect(Collectors.joining("."));
        }
        return wrapValue(value);
    }

    public String wrapValue(String value) {
        if ("*".equals(value))
            return value;
        if (openingIdentifier == null || openingIdentifier.isEmpty() ||
                closingIdentifier == null || closingIdentifier.isEmpty()) {
            return value;
        }
        return openingIdentifier + value.replace(closingIdentifier, closingIdentifier + closingIdentifier)
                + closingIdentifier;
    }

    protected String parameter(SqlResult ctx, Object parameter) {
        if (parameter instanceof UnsafeLiteral) {
            return ((UnsafeLiteral) parameter).getValue();
        }
        ctx.getBindings().add(parameter);
        return parameterPlaceholder;
    }

    protected String wrapIdentifiers(String input) {
        String result = input;
        result = result.replace("[", openingIdentifier).replace("]", closingIdentifier);
        result = result.replace("{", openingIdentifier).replace("}", closingIdentifier);
        return result;
    }

    public String compileRandom(String seed) {
        return "RANDOM()";
    }

    public String compileLower(String value) {
        return "LOWER(" + value + ")";
    }

    public String compileUpper(String value) {
        return "UPPER(" + value + ")";
    }

    public String compileTrue() {
        return "true";
    }

    public String compileFalse() {
        return "false";
    }

    protected Method findCompilerMethodInfo(Class<?> clauseType, String methodName) {
        return _compileConditionMethodsProvider.getMethodInfo(clauseType, methodName);
    }

    /**
     * Compile raw condition
     */
    protected String compileRawCondition(SqlResult ctx, RawCondition x) {
        if (x.getBindings() != null) {
            ctx.getBindings().addAll(Arrays.asList(x.getBindings()));
        }
        return wrapIdentifiers(x.getExpression());
    }

    /**
     * Compile query condition (column comparison with subquery)
     */
    protected String compileQueryCondition(SqlResult ctx, QueryCondition<?> x) {
        SqlResult subCtx = compileSelectQuery(x.getQuery());
        ctx.getBindings().addAll(subCtx.getBindings());

        return wrap(x.getColumn()) + " " + checkOperator(x.getOperator()) + " (" + subCtx.getRawSql() + ")";
    }


    /**
     * Compile subquery condition (subquery comparison with value)
     */
    protected String compileSubQueryCondition(SqlResult ctx, SubQueryCondition<?> x) {
        SqlResult subCtx = compileSelectQuery(x.getQuery());
        ctx.getBindings().addAll(subCtx.getBindings());

        return "(" + subCtx.getRawSql() + ") " + checkOperator(x.getOperator()) + " " + parameter(ctx, x.getValue());
    }

    /**
     * Compile basic condition (column operator value)
     */
    protected String compileBasicCondition(SqlResult ctx, BasicCondition x) {
        String sql = wrap(x.getColumn()) + " " + checkOperator(x.getOperator()) + " " + parameter(ctx, x.getValue());

        if (x.isNot()) {
            return "NOT (" + sql + ")";
        }

        return sql;
    }

    public Object resolve(SqlResult ctx, Object value) {
        if (value instanceof UnsafeLiteral) {
            return ((UnsafeLiteral) value).getValue();
        }
        if (value instanceof Variable) {
            Variable var = (Variable) value;
            return ctx.getQuery().findVariable(var.getName());
        }
        return value;
    }

    /**
     * Compile basic string condition (LIKE, STARTS, ENDS, CONTAINS)
     */
    protected String compileBasicStringCondition(SqlResult ctx, BasicStringCondition x) {
        String column = wrap(x.getColumn());

        Object resolvedValue = resolve(ctx, x.getValue());
        String value;

        if (resolvedValue instanceof String) {
            value = (String) resolvedValue;
        } else if (resolvedValue != null) {
            value = resolvedValue.toString();
        } else {
            throw new IllegalArgumentException("Expecting a non-null string value");
        }

        String method = x.getOperator();
        Set<String> stringOperators = new HashSet<>(Arrays.asList("starts", "ends", "contains", "like"));

        if (stringOperators.contains(x.getOperator())) {
            method = "LIKE";

            switch (x.getOperator()) {
                case "starts":
                    value = value + "%";
                    break;
                case "ends":
                    value = "%" + value;
                    break;
                case "contains":
                    value = "%" + value + "%";
                    break;
                default:
                    // like - no modification needed
                    break;
            }
        }

        String sql;

        if (!x.isCaseSensitive()) {
            column = compileLower(column);
            value = value.toLowerCase();
        }

        if (x.getValue() instanceof UnsafeLiteral) {
            sql = column + " " + checkOperator(method) + " " + value;
        } else {
            sql = column + " " + checkOperator(method) + " " + parameter(ctx, value);
        }

        if (x.getEscapeCharacter() != null && !x.getEscapeCharacter().isEmpty()) {
            sql = sql + " ESCAPE '" + x.getEscapeCharacter() + "'";
        }

        return x.isNot() ? "NOT (" + sql + ")" : sql;
    }

    /**
     * Compile basic date condition
     */
    protected String compileBasicDateCondition(SqlResult ctx, BasicDateCondition x) {
        String column = wrap(x.getColumn());
        String op = checkOperator(x.getOperator());

        String part = x.getPart() != null ? x.getPart().toUpperCase() : "";
        String sql = part + "(" + column + ") " + op + " " + parameter(ctx, x.getValue());

        return x.isNot() ? "NOT (" + sql + ")" : sql;
    }

    /**
     * Compile nested condition
     */
    protected String compileNestedCondition(SqlResult ctx, NestedCondition<?> x) {
        String engineCode = getEngineCode();

        if (!(x.getQuery().hasComponent("where", engineCode) ||
                x.getQuery().hasComponent("having", engineCode))) {
            return null;
        }

        String clause = x.getQuery().hasComponent("where", engineCode) ? "where" : "having";

        List<AbstractCondition> clauses = x.getQuery().getComponents(clause, engineCode);

        String sql = compileConditions(ctx, clauses);

        return x.isNot() ? "NOT (" + sql + ")" : "(" + sql + ")";
    }

    /**
     * Compile two columns condition
     */
    protected String compileTwoColumnsCondition(SqlResult ctx, TwoColumnsCondition clause) {
        String op = clause.isNot() ? "NOT " : "";
        return op + wrap(clause.getFirst()) + " " + checkOperator(clause.getOperator()) + " "
                + wrap(clause.getSecond());
    }

    /**
     * Compile between condition
     */
    protected <T> String compileBetweenCondition(SqlResult ctx, BetweenCondition<T> item) {
        String between = item.isNot() ? "NOT BETWEEN" : "BETWEEN";
        String lower = parameter(ctx, item.getLower());
        String higher = parameter(ctx, item.getHigher());

        return wrap(item.getColumn()) + " " + between + " " + lower + " AND " + higher;
    }

    /**
     * Compile IN condition with values
     */
    protected <T> String compileInCondition(SqlResult ctx, InCondition<T> item) {
        String column = wrap(item.getColumn());

        if (item.getValues() == null || item.getValues().isEmpty()) {
            if (item.isNot()) {
                return "1 = 1 /* NOT IN [empty list] */";
            } else {
                return "1 = 0 /* IN [empty list] */";
            }
        }

        String inOperator = item.isNot() ? "NOT IN" : "IN";
        String values = parameterize(ctx, item.getValues());

        return column + " " + inOperator + " (" + values + ")";
    }

    public String parameterize(SqlResult ctx, List<?> values) {
        return values.stream()
                .map(v -> parameter(ctx, v))
                .collect(Collectors.joining(", "));
    }

    /**
     * Compile IN condition with subquery
     */
    protected String compileInQueryCondition(SqlResult ctx, InQueryCondition item) {
        SqlResult subCtx = compileSelectQuery(item.getQuery());
        ctx.getBindings().addAll(subCtx.getBindings());

        String inOperator = item.isNot() ? "NOT IN" : "IN";

        return wrap(item.getColumn()) + " " + inOperator + " (" + subCtx.getRawSql() + ")";
    }

    /**
     * Compile NULL condition
     */
    protected String compileNullCondition(SqlResult ctx, NullCondition item) {
        String op = item.isNot() ? "IS NOT NULL" : "IS NULL";
        return wrap(item.getColumn()) + " " + op;
    }

    /**
     * Compile boolean condition
     */
    protected String compileBooleanCondition(SqlResult ctx, BooleanCondition item) {
        String column = wrap(item.getColumn());
        String value = item.isValue() ? compileTrue() : compileFalse();
        String op = item.isNot() ? "!=" : "=";

        return column + " " + op + " " + value;
    }

    /**
     * Compile EXISTS condition
     */
    protected String compileExistsCondition(SqlResult ctx, ExistsCondition item) {
        String op = item.isNot() ? "NOT EXISTS" : "EXISTS";

        // Remove unneeded components
        Query query = item.getQuery().clone();

        if (omitSelectInsideExists) {
            query.clearComponent("select").selectRaw("1");
        }

        SqlResult subCtx = compileSelectQuery(query);
        ctx.getBindings().addAll(subCtx.getBindings());

        return op + " (" + subCtx.getRawSql() + ")";
    }

}