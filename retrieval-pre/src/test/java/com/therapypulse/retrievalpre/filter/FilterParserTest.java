package com.therapypulse.retrievalpre.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class FilterParserTest {

    private final FilterParser parser = new FilterParser();

    private MetadataFilter parse(String logic, String... clauses) {
        return parser.parse(List.of(clauses), logic).orElseThrow();
    }

    private InvalidFilterException rejected(String logic, String... clauses) {
        try {
            parser.parse(List.of(clauses), logic);
        } catch (InvalidFilterException e) {
            return e;
        }
        throw new AssertionError("Expected InvalidFilterException");
    }

    @Test
    void nullFilterFallsThrough() {
        assertThat(parser.parse(null, null)).isEmpty();
    }

    @Test
    void blankFiltersFallThrough() {
        assertThat(parser.parse(List.of("", "  "), "or")).isEmpty();
    }

    @Test
    void parsesSingleClauseAndNormalizesChoice() {
        MetadataFilter filter = parse(null, "source_type:eq:pdf");
        assertThat(filter.logic()).isEqualTo(LogicalOperator.AND);
        assertThat(filter.clauses()).hasSize(1);
        assertThat(filter.clauses().get(0).operator()).isEqualTo(FilterOperator.EQ);
        assertThat(filter.clauses().get(0).value()).isEqualTo("PDF");
    }

    @Test
    void parsesAndFilterWithIntegerValue() {
        MetadataFilter filter = parse("and", "source_type:eq:PDF", "page:gte:10");
        assertThat(filter.describe()).isEqualTo("source_type eq PDF AND page gte 10");
        assertThat(filter.clauses().get(1).value()).isEqualTo(10);
    }

    @Test
    void parsesOrFilter() {
        MetadataFilter filter = parse("OR", "source_type:eq:HTML", "version:gt:1");
        assertThat(filter.logic()).isEqualTo(LogicalOperator.OR);
        assertThat(filter.describe()).isEqualTo("source_type eq HTML OR version gt 1");
    }

    @Test
    void parsesInWithSeveralValues() {
        MetadataFilter filter = parse(null, "source_type:in:PDF|HTML");
        assertThat(filter.clauses().get(0).values()).containsExactly("PDF", "HTML");
    }

    @Test
    void keepsColonsInsideValue() {
        MetadataFilter filter = parse(null, "source_url:eq:https://www.who.int/news-room");
        assertThat(filter.clauses().get(0).value()).isEqualTo("https://www.who.int/news-room");
    }

    @Test
    void rejectsUnknownFieldAndListsValidFields() {
        InvalidFilterException e = rejected(null, "password:eq:x");
        assertThat(e.errors().get(0)).contains("Unknown field 'password'").contains("source_type").contains("page");
    }

    @Test
    void rejectsUnknownOperator() {
        assertThat(rejected(null, "page:like:1").errors().get(0)).contains("Unknown operator 'like'");
    }

    @Test
    void rejectsRangeOperatorOnTextField() {
        assertThat(rejected(null, "source:gt:a").errors().get(0)).contains("not allowed for field 'source'");
    }

    @Test
    void rejectsNonNumericValueForIntegerField() {
        assertThat(rejected(null, "page:eq:ten").errors().get(0)).contains("must be a whole number");
    }

    @Test
    void rejectsValueOutsideChoices() {
        assertThat(rejected(null, "source_type:eq:DOCX").errors().get(0)).contains("must be one of");
    }

    @Test
    void rejectsInjectionAttempt() {
        assertThat(rejected(null, "source:eq:x' OR 1=1 --").errors().get(0)).contains("not allowed");
        assertThat(rejected(null, "source:eq:a\" || $.page > 0").errors().get(0)).contains("not allowed");
    }

    @Test
    void rejectsWrongFormatAndEmptyValue() {
        assertThat(rejected(null, "page").errors().get(0)).contains("field:operator:value");
        assertThat(rejected(null, "page:eq:").errors().get(0)).contains("no value");
    }

    @Test
    void rejectsInvalidLogic() {
        assertThat(rejected("xor", "page:eq:1").errors().get(0)).contains("logic must be 'and' or 'or'");
    }

    @Test
    void rejectsTooManyClauses() {
        List<String> many = new ArrayList<>();
        for (int i = 0; i <= FilterParser.MAX_CLAUSES; i++) {
            many.add("page:eq:" + i);
        }
        assertThatThrownBy(() -> parser.parse(many, null))
                .isInstanceOf(InvalidFilterException.class)
                .hasMessageContaining("At most");
    }

    @Test
    void collectsAllErrorsAtOnce() {
        InvalidFilterException e = rejected(null, "foo:eq:1", "page:eq:x");
        assertThat(e.errors()).hasSize(2);
    }
}