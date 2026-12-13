package io.sourceripple.unit.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sourceripple.exception.UnsupportedContentException;
import io.sourceripple.service.content.NormalizedDocument;
import io.sourceripple.service.content.NormalizedSection;
import io.sourceripple.service.content.OpenApiAdapter;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class OpenApiAdapterTest {

    private static final String SPEC = """
            {
              "openapi": "3.0.3",
              "info": {"title": "Payments API", "version": "2026-12-01"},
              "paths": {
                "/v1/charges": {
                  "get": {"summary": "List charges", "parameters": [
                    {"name": "limit", "in": "query", "schema": {"type": "integer", "minimum": 1, "maximum": 100}}],
                    "responses": {"200": {"description": "A page of charges."}}},
                  "post": {"summary": "Create a charge", "operationId": "createCharge",
                    "requestBody": {"required": true, "content": {"application/json": {
                      "schema": {"$ref": "#/components/schemas/CreateCharge"}}}},
                    "responses": {"201": {"description": "The new charge.", "content": {"application/json": {
                      "schema": {"$ref": "#/components/schemas/Charge"}}}}}}
                },
                "/v1/refunds": {
                  "post": {"summary": "Refund a charge",
                    "requestBody": {"content": {"application/json": {
                      "schema": {"$ref": "#/components/schemas/CreateRefund"}}}},
                    "responses": {"201": {"description": "The new refund."}}}
                }
              },
              "components": {"schemas": {
                "CreateCharge": {"type": "object", "required": ["amount", "currency"], "properties": {
                  "amount": {"type": "integer", "description": "Amount in cents."},
                  "currency": {"type": "string", "enum": ["usd", "eur"]},
                  "customer": {"$ref": "#/components/schemas/Customer"}}},
                "CreateRefund": {"type": "object", "properties": {"charge": {"type": "string"}}},
                "Charge": {"type": "object", "properties": {"id": {"type": "string"}, "amount": {"type": "integer"}}},
                "Customer": {"type": "object", "properties": {"email": {"type": "string", "format": "email"}}}
              }}
            }
            """;

    private final OpenApiAdapter adapter = new OpenApiAdapter();

    @Test
    void eachOperationIsASectionKeyedByMethodAndPath() {
        NormalizedDocument document = adapt(SPEC);

        assertThat(document.title()).isEqualTo("Payments API");
        assertThat(document.sections()).extracting(NormalizedSection::key, NormalizedSection::title).containsExactly(
                org.assertj.core.groups.Tuple.tuple("GET /v1/charges", "List charges"),
                org.assertj.core.groups.Tuple.tuple("POST /v1/charges", "Create a charge"),
                org.assertj.core.groups.Tuple.tuple("POST /v1/refunds", "Refund a charge"));
        assertThat(text(document, "POST /v1/charges")).isEqualTo("""
                Operation ID createCharge
                Request body (required)
                  application/json: CreateCharge
                    amount (required): integer. Amount in cents.
                    currency (required): string (one of eur, usd)
                    customer: Customer
                      email: string (email)
                Responses
                  201: The new charge.
                    application/json: Charge
                      amount: integer
                      id: string""");
        assertThat(text(document, "GET /v1/charges")).contains("query limit: integer (minimum 1, maximum 100)");
    }

    @Test
    void renamingARequestFieldChangesOnlyTheOperationsThatUseIt() {
        Map<String, String> before = hashes(adapt(SPEC));
        Map<String, String> after = hashes(adapt(SPEC.replace("\"amount\", \"currency\"", "\"amount_cents\", \"currency\"")
                .replace("\"amount\": {\"type\": \"integer\", \"description\"", "\"amount_cents\": {\"type\": \"integer\", \"description\"")));

        assertThat(after.keySet()).isEqualTo(before.keySet());
        assertThat(before.keySet().stream().filter(key -> !before.get(key).equals(after.get(key))))
                .containsExactly("POST /v1/charges");
    }

    @Test
    void keyOrderAndWhitespaceAreNotChanges() {
        String reordered = """
                {"components": {"schemas": {
                   "Customer": {"properties": {"email": {"format": "email", "type": "string"}}, "type": "object"},
                   "Charge": {"properties": {"amount": {"type": "integer"}, "id": {"type": "string"}}, "type": "object"},
                   "CreateRefund": {"properties": {"charge": {"type": "string"}}, "type": "object"},
                   "CreateCharge": {"properties": {
                       "customer": {"$ref": "#/components/schemas/Customer"},
                       "currency": {"enum": ["eur", "usd"], "type": "string"},
                       "amount": {"description": "Amount   in\\n cents.", "type": "integer"}},
                     "required": ["currency", "amount"], "type": "object"}}},
                 "paths": {
                   "/v1/refunds": {"post": {"responses": {"201": {"description": "The new refund."}},
                     "requestBody": {"content": {"application/json": {
                       "schema": {"$ref": "#/components/schemas/CreateRefund"}}}}, "summary": "Refund a charge"}},
                   "/v1/charges": {
                     "post": {"responses": {"201": {"content": {"application/json": {
                         "schema": {"$ref": "#/components/schemas/Charge"}}}, "description": "The  new charge."}},
                       "requestBody": {"content": {"application/json": {
                         "schema": {"$ref": "#/components/schemas/CreateCharge"}}}, "required": true},
                       "operationId": "createCharge", "summary": "Create a charge"},
                     "get": {"responses": {"200": {"description": "A page of charges."}}, "parameters": [
                       {"schema": {"maximum": 100, "minimum": 1, "type": "integer"}, "in": "query", "name": "limit"}],
                       "summary": "List charges"}}},
                 "info": {"version": "2026-12-01", "title": "Payments API"},
                 "openapi": "3.0.3"}
                """;

        assertThat(adapt(reordered).contentSha256()).isEqualTo(adapt(SPEC).contentSha256());
    }

    @Test
    void aYamlDocumentReadsTheSameAsItsJson() {
        String yaml = """
                openapi: 3.0.3
                info:
                  title: Payments API
                paths:
                  /v1/refunds:
                    post:
                      summary: Refund a charge
                      requestBody:
                        content:
                          application/json:
                            schema:
                              type: object
                              properties:
                                charge: {type: string}
                      responses:
                        '201':
                          description: The new refund.
                """;

        NormalizedDocument document = adapt(yaml);

        assertThat(document.sections()).extracting(NormalizedSection::key).containsExactly("POST /v1/refunds");
        assertThat(text(document, "POST /v1/refunds")).isEqualTo(text(adapt(SPEC), "POST /v1/refunds")
                .replace("application/json: CreateRefund", "application/json: object"));
    }

    @Test
    void aReferenceOutsideTheDocumentIsWrittenDownAndNotFollowed() {
        String spec = SPEC.replace("{\"$ref\": \"#/components/schemas/CreateRefund\"}",
                "{\"$ref\": \"https://schemas.vendor.example/refund.json#/CreateRefund\"}");

        assertThat(text(adapt(spec), "POST /v1/refunds")).contains(
                "application/json: https://schemas.vendor.example/refund.json#/CreateRefund"
                        + " (outside this document, not fetched)");
    }

    @Test
    void aSchemaThatRefersToItselfStopsAtItsName() {
        String spec = """
                {"openapi": "3.1.0", "info": {"title": "Tree"}, "paths": {"/nodes": {"get": {"responses": {
                  "200": {"description": "A tree.", "content": {"application/json": {
                    "schema": {"$ref": "#/components/schemas/Node"}}}}}}}},
                 "components": {"schemas": {"Node": {"type": "object", "properties": {
                   "children": {"type": "array", "items": {"$ref": "#/components/schemas/Node"}}}}}}}
                """;

        assertThat(text(adapt(spec), "GET /nodes")).endsWith("""
                application/json: Node
                      children: array
                        items: Node""");
    }

    @Test
    void parametersOnThePathApplyToEachOperationUnlessItSetsItsOwn() {
        String spec = """
                {"openapi": "3.0.0", "info": {"title": "Charges"}, "paths": {"/v1/charges/{id}": {
                  "parameters": [{"name": "id", "in": "path", "required": true, "schema": {"type": "string"}},
                                 {"$ref": "#/components/parameters/Version"}],
                  "get": {"responses": {"200": {"description": "The charge."}}},
                  "delete": {"parameters": [{"name": "id", "in": "path", "required": true, "deprecated": true,
                    "schema": {"type": "string"}}], "responses": {"204": {"description": "Deleted."}}}}},
                 "components": {"parameters": {"Version": {"name": "Api-Version", "in": "header",
                   "schema": {"type": "string"}}}}}
                """;
        NormalizedDocument document = adapt(spec);

        assertThat(text(document, "GET /v1/charges/{id}")).contains("""
                Parameters
                  path id (required): string
                  header Api-Version: string""");
        assertThat(text(document, "DELETE /v1/charges/{id}")).contains("path id (required, deprecated): string");
    }

    @Test
    void aVeryLongOperationIsCutToTheSectionLimit() {
        String properties = IntStream.range(0, 3000)
                .mapToObj(i -> "\"field_" + i + "\": {\"type\": \"string\", \"description\": \"Field number " + i + ".\"}")
                .collect(Collectors.joining(","));
        String spec = "{\"openapi\": \"3.0.0\", \"info\": {\"title\": \"Big\"}, \"paths\": {\"/big\": {\"post\": {"
                + "\"requestBody\": {\"content\": {\"application/json\": {\"schema\": {\"type\": \"object\", "
                + "\"properties\": {" + properties + "}}}}}, \"responses\": {}}}}}";

        String text = text(adapt(spec), "POST /big");

        assertThat(text).hasSizeLessThan(21_000).endsWith("The rest of this operation is too long to show.");
    }

    @Test
    void swaggerTwoAndOtherJsonAreRejectedWithAReason() {
        assertThatThrownBy(() -> adapt("{\"swagger\": \"2.0\", \"paths\": {}}"))
                .isInstanceOf(UnsupportedContentException.class).hasMessageContaining("Swagger 2.0");
        assertThatThrownBy(() -> adapt("{\"items\": [1, 2, 3]}"))
                .isInstanceOf(UnsupportedContentException.class).hasMessageContaining("not an OpenAPI 3 document");
        assertThatThrownBy(() -> adapt("{\"openapi\": "))
                .isInstanceOf(UnsupportedContentException.class).hasMessageContaining("JSON or YAML");
    }

    private NormalizedDocument adapt(String spec) {
        return adapter.adapt(spec.getBytes(StandardCharsets.UTF_8), null, "https://docs.vendor.example/openapi.json",
                null);
    }

    private static String text(NormalizedDocument document, String key) {
        return document.sections().stream().filter(section -> section.key().equals(key)).findFirst().orElseThrow()
                .text();
    }

    private static Map<String, String> hashes(NormalizedDocument document) {
        return document.sections().stream().collect(Collectors.toMap(NormalizedSection::key, NormalizedSection::sha256));
    }
}
