#### note: Query builder (SqlKata java)
### Compilers
Compilers
Compilers are the component responsible to transform a Query instance to a SQL string that can be executed directly by the database engine.

Supported compilers
Currently, query builder supports natively the following compilers Sql Server, SQLite, MySql, PostgreSql, Oracle and Firebird.

Some noticeable difference
Theoretically the output of different compilers should be similar, this is true for the 80% of the cases, however in some edge cases the output can be very different, for instance take a look how the Limit and Offset clause get compiled in each compiler

```java
new Query("Posts").Limit(10).Offset(20);
```
Sql Server
```java
SELECT * FROM [Posts] ORDER BY (SELECT 0) OFFSET 20 ROWS FETCH NEXT 10 ROWS ONLY
```
Legacy Sql Server (< 2012)
```java
SELECT * FROM (
    SELECT *, ROW_NUMBER() OVER (ORDER BY (SELECT 0)) AS [row_num] FROM [Posts]
) WHERE [row_num] BETWEEN 21 AND 30
```
MySql
```java
SELECT * FROM `Posts` LIMIT 10 OFFSET 20
```
PostgreSql
```java
SELECT * FROM "Posts" LIMIT 10 OFFSET 20
```

In this documentation, we will display the queries compiled by the SqlServer Compiler only, except for the queries where the output is not the same.


### Select 
Select
Column
Select a single or many columns
```java
new Query("Posts").Select("Id", "Title", "CreatedAt as Date");
```

```java
SELECT [Id], [Title], [CreatedAt] AS [Date] FROM [Posts]
```
Note: You can use the as keyword to alias a column in the select list

Sub query
Select from a sub query
```java
var countQuery = new Query("Comments").WhereColumns("Comments.PostId", "=", "Posts.Id").AsCount();
```
```java
var query = new Query("Posts").Select("Id").Select(countQuery, "CommentsCount");
SELECT [Id], (SELECT COUNT(*) AS [count] FROM [Comments] WHERE [Comments].[PostId] = [Posts].[Id]) AS [CommentsCount] FROM [Posts]
```

Raw
Your friend when you need the full freedom

```java
new Query("Posts").Select("Id").SelectRaw("count(1) over(partition by AuthorId) as PostsByAuthor")
```

```java
SELECT [Id], count(1) over(partition by AuthorId) as PostsByAuthor FROM [Posts]
```

Identify columns and tables inside Raw
You can wrap your identifier inside [ and ] so they get recognized by query builder as an identifier, so we can rewrite the same example above as
```java
new Query("Posts").Select("Id").SelectRaw("count(1) over(partition by [AuthorId]) as [PostsByAuthor]")
```

Now AuthorId and PostsByAuthor get wrapped with the compiler identifiers, this is helpful especially for case sensitive engine like PostgreSql.

In SqlServer
```java
SELECT [Id], count(1) over(partition by [AuthorId]) as [PostsByAuthor] FROM [Posts]
```
In Postgres
```java
SELECT "Id", count(1) over(partition by "AuthorId") as "PostsByAuthor" FROM "Posts"
```
In MySql
```java
SELECT `Id`, count(1) over(partition by `AuthorId`) as `PostsByAuthor` FROM `Posts`
```

Expanding Columns Expression (Braces Expansions)
Starting v1.1.2, you can use the Braces Expansions feature, to select multiple columns at the same time. This will allow you to write the same query in a more compact way.
```java
new Query("Users")
    .Join("Profiles", "Profiles.UserId", "Users.Id")
    .Select(
        "Users.{Id, Name, LastName}",
        "Profiles.{GithubUrl, Website, Stars}"
    )
```
Same as writing
```java
new Query("Users")
    .Join("Profiles", "Profiles.UserId", "Users.Id")
    .Select(
        "Users.Id",
        "Users.Name",
        "Users.LastName",
        "Profiles.GithubUrl",
        "Profiles.Website",
        "Profiles.Stars"
    )
```
```java
SELECT
  [Users].[Id],
  [Users].[Name],
  [Users].[LastName],
  [Profiles].[GithubUrl],
  [Profiles].[Website],
  [Profiles].[Stars]
FROM
  [Users]
  INNER JOIN [Profiles] ON [Profiles].[UserId] = [Users].[Id]
```

### From 
From
From a Table or View
The Query constructor takes an optional parameter to set the from clause

```java
new Query("Posts");
```

Or you can use the From method to set it
```java
new Query().From("Posts");
```
```java
SELECT * FROM [Posts]
```

Alias
To alias the table you should use the as syntax
```java
new Query("Posts as p")
```
```java
SELECT * FROM [Posts] AS [p]
```

From a Sub Query
You can select from a sub query by passing a Query instance to the From method or you can use the Lambda function overload.
```java
var fewMonthsAgo = DateTime.UtcNow.AddMonths(-6);
var oldPostsQuery = new Query("Posts").Where("Date", "<", fewMonthsAgo).As("old");

var query = new Query().From(oldPostsQuery).OrderByDesc("Date");
```
```java
SELECT * FROM (SELECT * FROM [Posts] WHERE [Date] < '2017-06-01 6:31:26') AS [old] ORDER BY [Date] DESC
```

From a Raw expression
The FromRaw method let you write raw expressions.

for example in SqlServer you can use the TABLESAMPLE to get a 10% sample of the total rows in the comments table.
```java
var query = new Query().FromRaw("Comments TABLESAMPLE SYSTEM (10 PERCENT)")
```
```java
SELECT * FROM Comments TABLESAMPLE SYSTEM (10 PERCENT)
```

Note: Remember you can use the [] to wrap identifiers word in your string

### Where 
Where
Query builder offers many useful methods to make it easy writing Where conditions.

All these methods comes with overloads for the NOT and OR operators.

So you can use OrWhereNull to apply a boolean OR operator and WhereNotNull or OrWhereNotNull to negate the condition.

Basic Where
The second parameter of the where method is optional and defaulting to = if omitted, so these two statements are totally the same.
```java
new Query("Posts").Where("Id", 10);
```

// since `=` is the default operator
```java
new Query("Posts").Where("Id", "=", 10);
new Query("Posts").WhereFalse("IsPublished").Where("Score", ">", 10);
```
```java
SELECT * FROM [Posts] WHERE [IsPublished] = 0 AND [Score] > 10
```

Note: The same apply for WhereNot, OrWhere and OrWhereNot.

Multiple fields
If you want to filter your query against multiple fields, pass an object that represents col/values.

```java
var query = new Query("Posts").Where(new {
    Year = 2017 ,
    CategoryId = 198 ,
    IsPublished = true,
});
```
```java
SELECT * FROM [Posts] WHERE [Year] = 2017 AND [CategoryId] = 198 AND [IsPublished] = True
```

WhereNull, WhereTrue and WhereFalse
To filter against NULL, boolean true and boolean false values.

```java
db.Query("Users").WhereFalse("IsActive").OrWhereNull("LastActivityDate");
```
```java
SELECT * FROM [Users] WHERE [IsActive] = cast(0 as bit) OR [LastActivityDate] IS NULL
```

Note: the above methods will put the values literally in the generated sql and do not use parameter bindings techniques.

Sub Query
You can pass a Query instance to compare a column against a sub query.
```java
var averageQuery = new Query("Posts").AsAverage("score");

var query = new Query("Posts").Where("Score", ">", averageQuery);
```
```java
SELECT * FROM [Posts] WHERE [Score] > (SELECT AVG([score]) AS [avg] FROM [Posts])
```

Note: The sub query should return one scalar cell to compare with, so you may need to set Limit(1) and select one column if needed

Nested conditions and Grouping
To group your conditions, just wrap them inside another Where block.

```java
new Query("Posts").Where(q =>
    q.WhereFalse("IsPublished").OrWhere("CommentsCount", 0)
);
```
```java
SELECT * FROM [Posts] WHERE ([IsPublished] = 0 OR [CommentsCount] = 0)
```

Comparing two columns
Use this method when you want to compare two columns together.
```java
new Query("Posts").WhereColumns("Upvotes", ">", "Downvotes");
```
```java
SELECT * FROM [Posts] WHERE [Upvotes] > [Downvotes]
```

Where In
Pass an IEnumerable<T> to apply the SQL WHERE IN condition.
```java
new Query("Posts").WhereNotIn("AuthorId", new [] {1, 2, 3, 4, 5});
```
```java
SELECT * FROM [Posts] WHERE [AuthorId] NOT IN (1, 2, 3, 4, 5)
```

You can pass a Query instance to filter against a sub query

```java
var blocked = new Query("Authors").Where("Status", "blocked").Select("Id");

new Query("Posts").WhereNotIn("AuthorId", blocked);
```
```java
SELECT * FROM [Posts] WHERE [AuthorId] NOT IN (SELECT [Id] FROM [Authors] WHERE [Status] = 'blocked')
```

Note: The sub query should return one column

Where Exists
To select all posts that have at least one comment.

```java
new Query("Posts").WhereExists(q =>
    q.From("Comments").WhereColumns("Comments.PostId", "=", "Posts.Id")
);
```
In Sql Server
```java
SELECT * FROM [Posts] WHERE EXISTS (SELECT TOP (1) 1 FROM [Comments] WHERE [Id] = [Posts].[Id])
```

In PostgreSql
```java
SELECT * FROM "Posts" WHERE EXISTS (SELECT 1 FROM "Comments" WHERE "Id" = "Posts"."Id" LIMIT 1)
```
Query builder tries to optimize the EXISTS query by disregarding the selected columns and limiting the result to 1 in order to provide a consistent behavior across all database engines.

Where Raw
The WhereRaw methods allow you to write anything not supported by the methods above, so it will give you the maximum flexibility.
```java
new Query("Posts").WhereRaw("lower(Title) = ?", "sql");
```
```java
SELECT * FROM [Posts] WHERE lower(Title) = 'sql'
```
Sometimes it's useful to wrap your table/columns by the engine identifier, this is helpful when the database is case sensitive like in PostgreSql, to do so just wrap your string with [ and ] and Query builder will put the correspondent identifiers.

```java
new Query("Posts").WhereRaw("lower([Title]) = ?", "sql");
```
In Sql Server
```java
SELECT * FROM [Posts] WHERE lower([Title]) = 'sql'
```
In PostgreSql
```java
SELECT * FROM "Posts" WHERE lower("Title") = 'sql'
```

### String Operations 
String Operations
 Query Builder provides WhereStarts, WhereEnds, WhereContains and WhereLike methods to deal with string like types.

By default all string operations are case insensitive, by applying the database LOWER() and converting the value provided to lowercase.

To override this behavior you can pass a boolean true to the last parameter caseSensitive of these methods.
```java
new Query("Posts").WhereEnds("Title", "Book")
```
```java
SELECT * FROM [Posts] WHERE LOWER([Title]) LIKE '%book'
```
Using the case sensitive overload
```java
new Query("Posts").WhereStarts("Title", "Book", true)
```
```java
SELECT * FROM [Posts] WHERE [Title] LIKE Book%
```
Using the native WhereLike method
```java
new Query("Posts").WhereLike("Title", "Book")
```
```java
SELECT * FROM "Posts" WHERE LOWER("Title") LIKE 'book'
```

Note: in WhereLike method, you have to put the wildcard % by yourself

You can also add an optional escape clause to all of the LIKE queries using the escapeCharacter argument:
```java
new Query("Posts").WhereLike("Title", @"%The \% Sign%", escapeCharacter=@"\")
```
```java
SELECT * FROM "Posts" WHERE LOWER("Title") LIKE '%The \% Sign%' ESCAPE '\'
```

### Date Operations 
Date Operations
 Query Builder provides WhereDate, WhereTime and WhereDatePart methods to deal with date columns.

this is useful if you want to query against a specific date part of the column.

WhereDate
let you query against the date part of a datetime column

```java
new Query("Posts").WhereDate("CreatedAt", "2018-04-01");
```
In Sql Server
```java
SELECT * FROM [Posts] WHERE CAST([CreatedAt] as date) = '2018-04-01'
```
In PostgreSql
```java
SELECT * FROM "Posts" WHERE "CreatedAt"::date = '2018-04-01'
```
In MySql
```java
SELECT * FROM `Posts` WHERE DATE(`CreatedAt`) = '2018-04-01'
```
WhereTime
let you query against the time part of a datetime column

```java
new Query("Posts").WhereTime("CreatedAt", ">", "16:30");
```
In Sql Server
```java
SELECT * FROM [Posts] WHERE CAST([CreatedAt] as time) > '16:30'
```
In PostgreSql
```java
SELECT * FROM "Posts" WHERE "CreatedAt"::time > '16:30'
```
In MySql
```java
SELECT * FROM `Posts` WHERE TIME(`CreatedAt`) > '16:30'
```
WhereDatePart
WhereDatePart accept a datePart argument to specify the part you want to query against, the available options are: date, time, year, month, day, hour and minute.

For example to get the posts created in the first of February.
```java
new Query("Posts").WhereDatePart("day", "CreatedAt", 1).WhereDatePart("month", "CreatedAt", 2);
```
In Sql Server
```java
SELECT * FROM [Posts] WHERE DATEPART(DAY, [CreatedAt]) = 1 AND DATEPART(MONTH, [CreatedAt]) = 2
```
In Postgres
```java
SELECT * FROM "Posts" WHERE DATE_PART('DAY', "CreatedAt") = 1 AND DATE_PART('MONTH', "CreatedAt") = 2
```
In MySql
```java
SELECT * FROM `Posts` WHERE DAY(`CreatedAt`) = 1 AND MONTH(`CreatedAt`) = 2
```


### Limit & Offset 
Limit and Offset
Limit and Offset allows you to limit the number of results returned from the database, this method is highly correlated with the OrderBy and OrderByDesc methods.

// latest posts
```java
var query = new Query("Posts").OrderByDesc("Date").Limit(10)
```
In Sql Server
```java
SELECT TOP (10) * FROM [Posts] ORDER BY [Date] DESC
```
In PostgreSql
```java
SELECT * FROM "Posts" ORDER BY "Date" DESC LIMIT 10
```
In MySql
```java
SELECT * FROM `Posts` ORDER BY `Date` DESC LIMIT 10
```
Skipping records (Offset)
if you want to skip some records, use the Offset method.

// latest posts
```java
var query = new Query("Posts").OrderByDesc("Date").Limit(10).Offset(5);
```
In Sql Server
```java
SELECT * FROM [Posts] ORDER BY [Date] DESC OFFSET 5 ROWS FETCH NEXT 10 ROWS
```
In Legacy Sql Server (< 2012)
```java
SELECT * FROM (SELECT *, ROW_NUMBER() OVER (ORDER BY [Date] DESC) AS [row_num] FROM [Posts]) AS [subquery] WHERE [row_num] 
BETWEEN 6 AND 15
```
In PostgreSql
```java
SELECT * FROM "Posts" ORDER BY "Date" DESC LIMIT 10 OFFSET 5
```
In MySql
```java
SELECT * FROM `Posts` ORDER BY `Date` DESC LIMIT 10 OFFSET 5
```
Data pagination
You can use the ForPage method to easily paginate your data.

```java
var posts = new Query("Posts").OrderByDesc("Date").ForPage(2);
```
By default this method will return 15 rows per page, you can override this value by passing an integer as a 2nd parameter.

Note: ForPage is 1-based so pass 1 for the first page

```java
var posts = new Query("Posts").OrderByDesc("Date").ForPage(3, 50);
```
Skip & Take
If you are coming from a Linq background here is a bonus for you. You can use the Skip and Take methods as aliases for Offset and Limit enjoy :)

### Join 
Join
Basic Join
To apply an inner join use the Join method

```java
var query = new Query("Posts").Join("Authors", "Authors.Id", "Posts.AuthorId");
```
The methods LeftJoin, RightJoin and CrossJoin have the same signature as the Join method.
```java
SELECT * FROM [Posts] INNER JOIN [Authors] ON [Authors].[Id] = [Posts].[AuthorId]
```
The 4th parameter is optional and default to =, pass any other operator to override the join operator.
```java
var query = new Query("Posts").Join("Comments", "Comments.Date", "Posts.Date", ">");
```
Join with a Sub Query
```java
var topComments = new Query("Comments").OrderByDesc("Likes").Limit(10);

var posts = new Query("Posts").LeftJoin(
    topComments.As("TopComments"), // Don't forget to alias the sub query
    j => j.On("TopComments.PostId", "Posts.Id")
);
```
```java
SELECT * FROM [Posts] LEFT JOIN (
    SELECT TOP (10) * FROM [Comments] ORDER BY [Likes] DESC
) AS [TopComments] ON ([TopComments].[PostId] = [Posts].[Id])
```
Warning: Always alias your sub queries with the As method

Advanced conditions
In some advanced cases you may need to apply some constraints on the join clause.

```java
var comments = new Query("comments").LeftJoin("Posts", j =>
    j.On("Posts.Id", "Comments.Id").WhereNotNull("Comments.AuthorId")
);
```
```java
SELECT * FROM [comments] LEFT JOIN [Posts] ON ([Posts].[Id] = [Comments].[Id] AND [Comments].[AuthorId] IS NOT NULL)
```

### Group 
Grouping
GroupBy
```java
var query = new Query("Comments")
                .Select("PostId")
                .SelectRaw("count(1) as count")
                .GroupBy("PostId");
```
```java
SELECT [PostId], count(1) as count FROM [Comments] GROUP BY [PostId]
```

GroupByRaw
```java
var query = new Query("Companies")
    .Select("Profit")
    .SelectRaw("COUNT(*) as count")
    .GroupByRaw("Profit WITH ROLLUP");
```
In PostgreSql
```java
SELECT "Profit", COUNT(*) as count FROM "Companies" GROUP BY Profit WITH ROLLUP
```

### Order 
Order
OrderBy
```java
var query = new Query("Comments").OrderBy("Date").OrderByDesc("Name");
```
```java
SELECT * FROM [Comments] ORDER BY [Date], [Name] DESC
```
OrderByRaw
```java
var query = new Query("Comments").OrderByRaw("[Likes] DESC NULLS LAST")
```
In PostgreSql
```java
SELECT * FROM "Comments" ORDER BY "Likes" DESC NULLS LAST
```

### Having 
Having
Having
```java
var commentsCount = new Query("Comments").Select("PostId").SelectRaw("count(1) as Count").GroupBy("PostId");

var query = new Query().From(commentsCount).Having("Count", ">", 100);
```
```java
SELECT * FROM (SELECT [PostId], count(1) as Count FROM [Comments] GROUP BY [PostId]) HAVING [Count] > 100
```

HavingRaw
```java
var query = new Query("Comments").Select("PostId").SelectRaw("count(1) as Count").GroupBy("PostId").HavingRaw("count(1) > 50");
```
```java
SELECT [PostId], count(1) as Count FROM [Comments] GROUP BY [PostId] HAVING count(1) > 50
```

Nested Having
If you want to nest the having conditions, you have to use the WhereX methods instead, the compiler will look for the Wheres conditions to compile the nested statements.

```java
var query = new Query("Comments")
    .Select("PostId")
    .SelectRaw("count(1) as Count")
    .GroupBy("PostId")
    .Having(q => q.Where("Count", ">", 50).OrWhere("Count", "<", 20));
```
```java
SELECT [PostId], count(1) as Count FROM [Comments] GROUP BY [PostId] HAVING ([Count] > 50 OR [Count] < 20)
```

### Union / Except / Intersect 
Combining Multiple Queries
Union / Except / Intersect
Query builder allows you to combine multiple queries using one of the following available operators union, intersect and except by providing the following methods Union, UnionAll, Intersect, IntersectAll, Except and ExceptAll.

the above methods accept either an instance of Query or a labmda expression
```java
var phones = new Query("Phones");
var laptops = new Query("Laptops");

var mobiles = laptops.Union(phones);
```
```java
(SELECT * FROM [Laptops]) UNION (SELECT * FROM [Phones])
```
Or by using the labmda overload
```java
var mobiles = new Query("Laptops").ExceptAll(q => q.From("OldLaptops"));
```
```java
(SELECT * FROM [Laptops]) EXCEPT ALL (SELECT * FROM [OldLaptops])
```
Combining Raw Expressions
You can always use the CombineRaw method to append raw expressions

```java
var mobiles = new Query("Laptops").CombineRaw("union all select * from OldLaptops");
```
```java
SELECT * FROM [Laptops] union all select * from OldLaptops
```
Off course you can use the table identifier characters [ and ] to instruct Query builder to wrap the tables/columns keywords.

```java
var mobiles = new Query("Laptops").CombineRaw("union all select * from [OldLaptops]");
```
```java
SELECT * FROM [Laptops] union all select * from [OldLaptops]
```


### Common Table Expression (With) 
Common Table Expression
A common table expression (CTE) can be thought of as a temporary result set

Some notes about the CTE approach
CTE are easier to read Nested queries are hard to inspect, you have to undertand all the nested queries first, then go up to the main query, while in the CTE approach, the read process is more natural, from top to bottom.

Ability to overload existing tables You can overload existing tables this may help for testing purposes.
In Sql, CTE is represented as a with clause.

With
To add a CTE to your query simply use the With method.

```java
var activePosts = new Query("Comments")
    .Select("PostId")
    .SelectRaw("count(1) as Count")
    .GroupBy("PostId")
    .HavingRaw("count(1) > 100");

var query = new Query("Posts")
    .With("ActivePosts", activePosts) // now you can consider ActivePosts as a regular table in the database
    .Join("ActivePosts", "ActivePosts.PostId", "Posts.Id")
    .Select("Posts.*", "ActivePosts.Count")
```
```java
WITH [ActivePosts] AS (
    SELECT [PostId], count(1) as Count FROM [Comments] GROUP BY [PostId] HAVING count(1) > 100
)
SELECT [Posts].*, [ActivePosts].[Count] FROM [Posts] INNER JOIN [ActivePosts] ON [ActivePosts].[PostId] = [Posts].[Id]
```

WithRaw
You can use the WithRaw method if you want to pass a raw Sql Expression.
```java
var query = new Query("Posts")
    .WithRaw("ActivePosts", "select PostId, count(1) as count from Comments having count(1) > ?", new [] {50}) // now you can consider ActivePosts as a regular table in the database
    .Join("ActivePosts", "ActivePosts.PostId", "Posts.Id")
    .Select("Posts.*", "ActivePosts.Count")
```
```java
WITH [ActivePosts] AS (
        select PostId, count(1) as count from Comments having count(1) > 50
)
SELECT [Posts].*, [ActivePosts].[Count] FROM [Posts] INNER JOIN [ActivePosts] ON [ActivePosts].[PostId] = [Posts].[Id]
```
As in the example above, you can pass an IEnumerable<object> to pass custom binding.


### Useful methods 

Advanced methods
Conditional Statements
Sometimes you need to do some actions only when certain conditions are met, in these cases you can use the When(condition, whenTrue, whenFalse = null) method.

```java
var query = db.Query("Transactions");

var amount = 100;

query.When(
    amount > 0,
    q => q.Select("Debit as Amount"),
    q => q.Select("Credit as Amount")
)
```
is the same as
```java
var query = db.Query("Transactions");

if(amount > 0)
{
    query.Select("Debit as Amount");
}
else
{
    query.Select("Credit as Amount");
}
```
Off course you can use it to build any part of the query.

Clone
Querys instances are mutable, this means that modifying the copied query will also change the original query.

To make a real clone of the query instance, you should use the Clone method.

```java
var baseQuery = new Query().Select("Id", "Name").Limit(10).OrderBy("Date");

var posts = baseQuery.Clone().From("Posts");
var authors = baseQuery.Clone().From("Authors").Limit(100); // override the limit value
var sites = baseQuery.Clone().From("Sites");
```
Engine specific queries
Query builder allows you to tune your queries against specific engines by using the ForXXX methods.

This is helpful when you want to apply some native functions, that are available in some vendors and not in others.

Casting Example
using Querybuilder.Extensions;

```java
var query = new Query("Posts")
    .Select("Id", "Title")
    .ForPostgreSql(q => q.SelectRaw("[Date]::date"))
    .ForSqlServer(q => q.SelectRaw("CAST([Date] as DATE)"));
```
In Sql Server
```java
SELECT [Id], [Title], CAST([Date] as DATE) FROM [Posts]
```
In PostgreSql
```java
SELECT "Id", "Title", "Date"::date FROM "Posts"
```
In this example, Mysql isn't affected
```java
SELECT `Id`, `Title` FROM `Posts`
```
Generating date series example
Another example is to generate a date series between two given dates, you can use the generate_series in PostgreSql, and use a Recursion CTE in SqlServer.

using Querybuilder.Extensions;
```java
var now = DateTime.UtcNow;
var format = "yyyy-MM-dd";

DateTime from = now.AddDays(-5).ToString(format),
         now.ToString(format);

var query = new Query()

.ForPostgreSql(q =>

    // everything written here is available to the Postgre Compiler only
    q.FromRaw("generate_series ( ?::timestamp, ?::timestamp, '1 day'::interval) dates", new[] { from, to })
    .SelectRaw("dates::date as date")
)

.ForSqlServer(q =>

    // everything written here is available to the SqlServer Compiler only
    q.WithRaw("range", @"SELECT CAST(? AS DATETIME) 'date'
        UNION ALL
        SELECT DATEADD(dd, 1, t.date) FROM range t WHERE DATEADD(dd, 1, t.date) <= ?", new[] { from, to }
    )
    .From("range")
)
```
Although it's quite complicated, don't worry just focus on the concept for now.

The following will output:

In Sql Server
```java
WITH [range] AS (
    SELECT CAST('2017-08-23' AS DATETIME) 'date'
    UNION ALL
    SELECT DATEADD(dd, 1, t.date)
    FROM range t
    WHERE DATEADD(dd, 1, t.date) <= '2017-08-28'
)
SELECT * FROM [range]
```
In PostgreSql
```java
SELECT dates::date as date FROM generate_series ( '2017-08-23'::timestamp, '2017-08-28'::timestamp, '1 day'::interval) dates
```
Off course you can use any method you want inside these lambdas


### Insert / Update / Delete 
Insert, Update and Delete
Note: Currently, the following clauses: using, order by, group by, having, join, limit, offset and distinct are totally ignored for the Insert, Update and Delete statements.

Insert
```java
var query = new Query("Books").AsInsert(new {
    Title = "Toyota Kata",
    CreatedAt = new DateTime(2009, 8, 4),
    Author = "Mike Rother"
});
```
```java
INSERT INTO [Books] ([Title], [CreatedAt], [Author]) VALUES ('Toyota Kata', '2009-08-04 00:00:00', 'Mike Rother')
```
Note: While executing the query you can get the inserted id using the InsertGetId() method

Insert Many
you can use the insert many overload to insert multiple records
```java
var cols = new [] {"Name", "Price"};

var data = new [] {
    new object[] { "A", 1000 },
    new object[] { "B", 2000 },
    new object[] { "C", 3000 },
};

var query = new Query("Products")
    .AsInsert(cols, data);
```
```java
INSERT INTO [Products] ([Name], [Price]) VALUES ("A", 1000), ("B", 2000), ("C", 3000)
```
Insert from Query
You can also insert records for the result of another Select Query.

```java
var cols = new [] { "Id", "Name", "Address" };
new Query("ActiveUsers").AsInsert(cols, new Query("Users").Where("Active", 1));
```
```java
INSERT INTO [ActiveUsers] ([Id], [Name], [Address]) SELECT * FROM [Users] WHERE [Active] = 1
```
Update
```java
var query = new Query("Posts").WhereNull("AuthorId").AsUpdate(new {
    AuthorId = 10
});
```
```java
UPDATE [Posts] SET [AuthorId] = 10 WHERE [AuthorId] IS NULL
```
Delete
```java
var query = new Query("Posts").Where("Date", ">", DateTime.UtcNow.AddDays(-30)).AsDelete();
```
```java
DELETE FROM [Posts] WHERE [Date] > ?
```