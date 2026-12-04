# Flyweight

`ExtractionRuleSetPool` shares compiled extraction rules keyed by an immutable
signature. Adapters receive document-specific bytes, charset and URL at each
call, so those inputs stay outside the shared rules.

```mermaid
classDiagram
    class ExtractionRuleSetPool {
        +get(signature) ExtractionRuleSet
        +defaultFor(kind) ExtractionRuleSet
    }
    class ExtractionRuleSet {
        +signature() Signature
    }
    SourceAdapterFactory --> ExtractionRuleSetPool : requests rules
    ExtractionRuleSetPool --> ExtractionRuleSet : shares equal rules
    ExtractionRuleSet --> Signature : identifies rules
    SourceAdapter ..> ExtractionRuleSet : uses shared rules
```

## Call path

`SourceAdapterFactory.adapt` calls `ExtractionRuleSetPool.defaultFor`, which uses
`get` to obtain or create the rule set. The factory passes that instance to the
adapter.

## Evidence

[U28 · ExtractionRuleSetPoolTest](../../backend/src/test/java/io/sourceripple/content/application/ExtractionRuleSetPoolTest.java)
checks object identity for equal signatures and distinct instances for distinct
signatures.
