# Reading experimental ModelInterface queries

This guide explains the code in the experimental section of
[`config/Main_queries_GLIMPSE-9.1.xml`](config/Main_queries_GLIMPSE-9.1.xml).
It assumes you have programmed before, but have not used XQuery. The examples
describe this catalog and ModelInterface's conventions; individual queries can
make different choices. Experimental queries are under development, so check
their calculations and assumptions against your model and data.

## CDATA, XML, XPath, and XQuery

The query file is XML. Each query has metadata, including a title, table axes,
and an `xPath` element containing the query. A simplified outline is:

```xml
<supplyDemandQuery title="Example">
  <axis1 name="region">region</axis1>
  <axis2 name="Year">demand-physical[@vintage]</axis2>
  <xPath buildList="true" dataName="input" group="false" sumAll="false"><![CDATA[
    (: XQuery goes here :)
  ]]></xPath>
  <comments>A description of the query.</comments>
</supplyDemandQuery>
```

`<![CDATA[` and `]]>` are **XML delimiters**, not a programming language.
They let the file contain text such as `<` and `&` without treating it as XML
markup. They do not validate or execute that text; the sequence `]]>` itself
ends the CDATA section. Most of the code discussed here is **XQuery**, evaluated
by BaseX. XQuery uses **XPath** expressions to navigate XML nodes. Some catalog
entries use a shorter XPath instead of a full XQuery program.

The XML surrounding the CDATA is configuration, not part of the XQuery. For
example, `axis1` and `axis2` tell ModelInterface how to interpret dimensions
of returned nodes for its table. The precise axes and `xPath` attributes vary
between queries; they do not themselves perform the calculation.

## XQuery syntax at a glance

### Values, variables, and sequences

- Variables begin with `$`, for example `$year`. `let $net := $prod - $use`
  binds a value; `:=` is not a mutable assignment like Python's `=`.
- A sequence is an ordered collection of zero or more items. `('TX', 'CA')`
  is a sequence, `('TX')` is a single item, and `()` is the empty sequence.
  Nested sequences are flattened. Unlike Python and Java, positions start at 1:
  `$regions[1]` is the first item, and `$regions[last()]` is the last.
- A function signature such as `$regions as xs:string*` says that the argument
  is a sequence of zero or more strings. `node()` is one XML node; `node()*`
  is zero or more nodes. `xs:string` without `*` requires exactly one string.
- `(: ... :)` is an XQuery comment, including across lines. Some special-looking
  comments in the catalog are also used as ModelInterface markers, as described
  below.

### Navigating XML with XPath

Given a current node or sequence of nodes:

| Syntax | Meaning |
| --- | --- |
| `$r/world` | Select `world` children of `$r`. |
| `$r/*` | Select all element children, regardless of element name. |
| `$r//physical-output` | Select matching descendant elements at any depth. |
| `$r/@name` | Select the `name` attribute. `$r/@*` selects all attributes. |
| `$r/*[@type='sector']` | Select children whose `type` attribute is `sector`. The expression in brackets is a predicate (filter). |
| `$r/ancestor::scenario` | Select enclosing `scenario` ancestors. `self::region` tests/selects the current node itself. |
| `$r//text()` | Select descendant text nodes, rather than the enclosing elements. |

For example, `@name = $regions` is a **general comparison**: it is true if
any value on the left equals any value on the right. This is useful for list
membership. XPath selects nodes; functions such as `string()`, `sum()`, and
`distinct-values()` extract or work with their values as needed.

### FLWOR expressions and functions

A common XQuery pattern is a FLWOR expression (pronounced "flower"):

```xquery
for $region in $regions
let $value := sum($region/amount)
where $value > 0
return $value
```

`for` iterates through a sequence; `let` binds a value for the current
iteration; `where` filters; and `return` produces the result for each surviving
iteration. `order by` is another optional clause. Clauses can be combined or
repeated, and a FLWOR expression must have a `return`. A `let` can also bind
several variables separated by commas. Nested expressions can have their own
`return`; match each `for` or `let` expression with the appropriate one.

Conditional expressions use `if (condition) then expression else expression`.
Useful operators include `and`, `or`, `!=`, and `div` (numeric division;
`/` is normally a path operator). `distinct-values()` removes duplicate
values; `exists()` tests for a nonempty sequence; `sum()` totals values and
returns zero for an empty sequence.

Functions can be defined before the main expression:

```xquery
declare function local:double($n as xs:double) as xs:double {
  $n * 2
};
local:double(3)
```

Here `local:` is the function's namespace prefix, the braces hold its body,
and the semicolon ends the declaration. The final expression calls the function.

### Constructing output nodes

XQuery can build XML as well as read it. For example:

```xquery
element emissions {
  attribute year { $year },
  attribute unit { 'MTC/EJ' },
  text { $emissions div $output }
}
```

This creates an `emissions` element with attributes and a text value. Commas
separate items in its content; braces contain expressions. `document { ... }`
constructs a document node. A computed name is possible, for example
`element { local-name($sector) } { $sector/@*, $content }` copies the sector's
element name and attributes into a new element.

Many experimental queries construct a new `scenario`/`region` hierarchy
around each calculated value and return its text node. The hierarchy gives
ModelInterface the context it needs to label the result; returning just a
number would not preserve that XML context. The exact inner hierarchy must
also match the query's configured axes.

### ModelInterface placeholders and conventions

Many full queries end with a call such as:

```xquery
local:run((:scenarios:), (:regions:), (:collection:))
```

These are syntactically XQuery comments, but ModelInterface replaces the exact
marker strings before execution. The first two become sequences containing the
selected scenario identifiers and regions. Scenario identifiers are assembled
as `name`, a space, and `date`. If no region is selected, the binding supplies
`Global`; queries such as the one below expand that value into region names.
The binding in this version replaces `(:collection:)` with `()` and adjusts
the corresponding `collection` parameter to accept an empty sequence; BaseX
uses the query's database context for `collection(())`. Do not assume the
literal marker call can simply be run outside ModelInterface without supplying
equivalent arguments and database context.

Some queries also use `(:collapse:)` as a ModelInterface table-display marker;
it is still a comment to XQuery. Some explicitly check the region sequence for
`__MI_ENABLE_TOTAL_ROWS__` to create their own aggregate rows. Do not assume
every query handles totals in the same way: inspect the query and the table
settings. For ratios, adding regional ratios is generally not the same as
dividing summed numerators by summed denominators.

## Worked example: Net Electricity Production (net only)

Find this query under **experimental (under development) → Other** in the 9.1
catalog. It calculates electricity production minus end-use electricity
consumption, by scenario, region, and year. Here is its complete CDATA body,
with explanatory source comments omitted and whitespace reformatted; the
`(:collapse:)` and runtime markers are retained:

```xquery
declare function local:append-hierarchy($parent as node(), $append as node()) as node() {
  let $scn := ($parent/self::scenario, $parent/ancestor::scenario)[1],
      $rgn := ($parent/self::region, $parent/ancestor::region)[1]
  return document { element scenario { $scn/@*, element region { $rgn/@*, $append } } }
};

declare function local:run($scenarios as xs:string*, $regions as xs:string*, $collection as xs:string) as node()* {
  let $regionsG := if(not($regions[1] = 'Global'))
                   then $regions
                   else distinct-values(collection($collection)/scenario/world/*[@type='region']/@name)
  return
  for $scenario in $scenarios, $region in $regionsG
  let $ss := tokenize($scenario, ' '),
      $sn := string-join($ss[position() < last()], ' '),
      $sd := $ss[last()],
      $currTree := collection($collection)/scenario[@name=$sn and @date=$sd]/world/*[@type='region' and @name=$region],
      $prodNodes := $currTree/*[@type='sector' (:collapse:)]//
        *[@type='technology' (:collapse:) and not(@name='elect_td_bld')]/
        *[@type='output' (:collapse:) and (@name='electricity' or @name='base load generation' or @name='intermediate generation' or @name='subpeak generation' or @name='peak generation' or @name='elect_td_bld')]/
        physical-output,
      $useNodes := $currTree/*[@type='sector' (:collapse:)]//*[@type='input' (:collapse:) and (@name='elect_td_bld' or @name='elect_td_ind' or @name='elect_td_trn')]/
        demand-physical[@unit='EJ'],
      $years := distinct-values(($prodNodes/@vintage, $useNodes/@vintage))
  where exists($currTree)
  for $year in $years
  let $prod := sum($prodNodes[@vintage=$year]),
      $use := sum($useNodes[@vintage=$year]),
      $net := $prod - $use
  where ($prod != 0 or $use != 0)
  return local:append-hierarchy($currTree,
    element input {
      attribute type {'input'},
      attribute name { 'Net (production - use)' },
      element demand-physical {
        attribute vintage {$year},
        attribute unit {'EJ'},
        text { round($net * 1000000) div 1000000 }
      }
    }
  )//text()
};

local:run((:scenarios:), (:regions:), (:collection:))
```

### Step-by-step

1. **Prepare the result wrapper.** `local:append-hierarchy` finds the scenario
   and region at or above `$parent`. In `(self, ancestor)[1]`, the current node
   is preferred when it matches; otherwise an ancestor is used. It constructs
   a new document with `scenario` and `region` elements, copies their
   attributes, and inserts `$append` inside the region.
2. **Resolve selected regions.** In `local:run`, if the first region is not
   `Global`, `$regionsG` is the supplied sequence. Otherwise, it is the
   distinct region names found in the collection. This discovery path is not
   restricted to one scenario; subsequent lookup uses the selected scenario.
3. **Choose a scenario and region.** The `for` clause visits each combination.
   `tokenize()` splits the scenario identifier on spaces; all tokens except the
   last are rejoined into `$sn`, and the last token becomes `$sd`. The database
   path selects a region whose scenario name, date, and region name match.
   Thus scenario names may contain spaces, but the code assumes the date is the
   last space-delimited token.
4. **Select the input nodes.** `$prodNodes` selects `physical-output` under
   sectors and technologies for the listed electricity output names, excluding
   the `elect_td_bld` technology. `$useNodes` selects `demand-physical` in EJ
   under the three named electricity inputs. `//` allows intermediate levels
   between sector and technology or input.
5. **Find years and calculate.** `$years` is the union of distinct `@vintage`
   values from production and use. For each year, the query sums matching
   production and use nodes separately and subtracts use from production. It
   skips missing regions and years where both sums are zero. A zero net value
   is still returned if either component is nonzero.
6. **Create and return a value.** The query constructs an `input` element with
   a `demand-physical` child, the year in `@vintage`, the unit `EJ`, and net
   rounded to six decimal places. The helper adds the scenario and region
   context; `//text()` returns the value node with that hierarchy as ancestors.
   The query's configured axes use `region` and `demand-physical[@vintage]`.
7. **Run with the selection.** The final call supplies the three markers that
   ModelInterface replaces when the query runs.

For example, if the matching 2030 nodes for TX sum to **10 EJ** of production
and **7 EJ** of use, the constructed value is **3 EJ** for TX in 2030. This is
an illustrative calculation, not actual model output.

### Important assumptions and troubleshooting

- The example explicitly filters consumption to `@unit='EJ'`, but does **not**
  filter or convert production units before labeling the result EJ. Confirm
  that selected production nodes are also in EJ and that the named inputs and
  outputs match your database. The query groups years by `@vintage`, not
  `@year`.
- If BaseX reports an incomplete FLWOR expression, check for a missing
  `return`, mismatched parentheses or braces, an unterminated XQuery comment,
  or a CDATA section that accidentally includes the next XML query. The
  reported line number is in the submitted query, not necessarily the same
  line number as the XML file.
- Check XML delimiters separately from XQuery syntax: an XML file can be
  well-formed even when the text inside CDATA is not a valid query. After
  editing the catalog, reload it or restart ModelInterface before testing.
- If a query runs but returns no rows, inspect the selected scenario and region,
  XML element names, `@type`, `@name`, `@unit`, and year attributes, as well as
  any `where` filters. A valid query is not necessarily a correct calculation.