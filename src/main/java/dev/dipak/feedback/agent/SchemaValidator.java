package dev.dipak.feedback.agent;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Validates tool input against the small JSON-Schema subset the tools use: type, required, properties,
 * additionalProperties=false, minimum, maximum, maxLength and enum. Model output is untrusted input, so
 * every tool call goes through this before any code runs.
 */
public final class SchemaValidator {
    private SchemaValidator() {}

    public static List<String> validate(JsonNode schema, JsonNode input) {
        List<String> errors = new ArrayList<>();
        if (input == null || !input.isObject()) {
            errors.add("input must be a JSON object");
            return errors;
        }
        JsonNode props = schema.path("properties");
        for (JsonNode required : schema.path("required")) {
            if (!input.hasNonNull(required.asText())) errors.add("missing required field: " + required.asText());
        }
        Iterator<String> names = input.fieldNames();
        while (names.hasNext()) {
            String name = names.next();
            JsonNode rule = props.get(name);
            if (rule == null) {
                if (schema.path("additionalProperties").asBoolean(true) == false) errors.add("unknown field: " + name);
                continue;
            }
            checkField(name, rule, input.get(name), errors);
        }
        return errors;
    }

    private static void checkField(String name, JsonNode rule, JsonNode value, List<String> errors) {
        if (value.isNull()) return;
        String type = rule.path("type").asText("");
        switch (type) {
            case "integer" -> {
                if (!value.isIntegralNumber()) { errors.add(name + " must be an integer"); return; }
                if (rule.has("minimum") && value.asLong() < rule.get("minimum").asLong()) errors.add(name + " is below the minimum");
                if (rule.has("maximum") && value.asLong() > rule.get("maximum").asLong()) errors.add(name + " is above the maximum");
            }
            case "string" -> {
                if (!value.isTextual()) { errors.add(name + " must be a string"); return; }
                if (rule.has("maxLength") && value.asText().length() > rule.get("maxLength").asInt()) errors.add(name + " is too long");
                if (rule.has("enum")) {
                    boolean found = false;
                    for (JsonNode allowed : rule.get("enum")) found |= allowed.asText().equals(value.asText());
                    if (!found) errors.add(name + " is not an allowed value");
                }
            }
            default -> errors.add(name + " has an unsupported schema type");
        }
    }
}
