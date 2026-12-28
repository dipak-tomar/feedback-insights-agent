package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaValidatorTest {
    private static final ObjectMapper M = new ObjectMapper();

    private static JsonNode j(String json) {
        try {
            return M.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private final JsonNode schema = j("""
            {"type":"object","additionalProperties":false,"required":["id","note"],
             "properties":{"id":{"type":"integer","minimum":1,"maximum":100},
                           "note":{"type":"string","maxLength":5},
                           "kind":{"type":"string","enum":["a","b"]}}}""");

    @Test
    void acceptsValidInput() {
        assertThat(SchemaValidator.validate(schema, j("{\"id\":3,\"note\":\"ok\",\"kind\":\"a\"}"))).isEmpty();
    }

    @Test
    void reportsEachProblem() {
        assertThat(SchemaValidator.validate(schema, j("{}"))).containsExactlyInAnyOrder(
                "missing required field: id", "missing required field: note");
        assertThat(SchemaValidator.validate(schema, j("{\"id\":\"x\",\"note\":\"ok\"}"))).contains("id must be an integer");
        assertThat(SchemaValidator.validate(schema, j("{\"id\":0,\"note\":\"ok\"}"))).contains("id is below the minimum");
        assertThat(SchemaValidator.validate(schema, j("{\"id\":101,\"note\":\"ok\"}"))).contains("id is above the maximum");
        assertThat(SchemaValidator.validate(schema, j("{\"id\":1,\"note\":\"too long\"}"))).contains("note is too long");
        assertThat(SchemaValidator.validate(schema, j("{\"id\":1,\"note\":\"ok\",\"kind\":\"z\"}"))).contains("kind is not an allowed value");
        assertThat(SchemaValidator.validate(schema, j("{\"id\":1,\"note\":\"ok\",\"extra\":1}"))).contains("unknown field: extra");
    }

    @Test
    void rejectsNonObjectInput() {
        assertThat(SchemaValidator.validate(schema, j("[1]"))).containsExactly("input must be a JSON object");
        assertThat(SchemaValidator.validate(schema, null)).containsExactly("input must be a JSON object");
    }
}
