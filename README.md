# Bloom Filter Engine

A compact membership check for the expensive question: is a key worth looking up on disk?

Consider a storage engine with thousands of immutable tables. If the filter says a key is absent, its table can be skipped. If it says the key might exist, the caller still has to inspect the table. There is no attempt to store the original keys.

## The bit budget

The constructor takes the anticipated number of distinct keys, n, and a target false-positive probability, p.

| Quantity | Calculation |
|:--|:--|
| Bit count m | ceil(−n × ln(p) / ln(2)²) |
| Hash positions k | round((m/n) × ln(2)), at least one |
| Estimated false-positive probability | (set bits / m) raised to k |

These are the conventional independent-hash approximations, not strict bounds. The implementation uses two 64-bit words of a SHA-256 digest to derive positions. Modulo collisions and correlations can affect the result.

```text
key ── SHA-256 ──> two words
                      |
                      v
              positions 2, 5, 8
              0 0 1 0 0 1 0 0 1
```

Each insertion sets bits; a query only returns false when at least one required bit is clear. Clearing a bit would damage other keys, so deletion is not supported.

## Experiment

The program inserts 10,000 distinct strings, then queries 10,000 different strings.

| Measured quantity | Result |
|:--|--:|
| Bit count | 95,851 |
| Positions per key | 7 |
| Fill ratio | 0.5177 |
| False positives | 76 / 10,000 |
| Observed false-positive rate | 0.76% |
| False negatives among inserted keys | 0 |

This is one deterministic workload, not a benchmark or a guarantee of the same rate for other workloads.

## Example

```java
var filter = new BloomFilter(10_000, 0.01);
filter.add("customer:128");
if (filter.mightContain("customer:128")) {
    // Consult the authoritative store.
}
```

## Trade-offs

Memory is O(m) bits plus implementation overhead, and each lookup hashes the key once and derives k positions. The filter is fixed-size and is not thread-safe under concurrent mutation. Adding more distinct keys than planned increases saturation. It does not persist to disk; rebuilding requires access to the keys.

## Build and test

Requires a JDK 17 or later. There are no external dependencies.

```bash
mkdir -p build
javac --release 17 -d build src/main/java/*.java src/test/java/*.java
java -cp build BloomFilterTest
```

Run the example with `java -cp build BloomFilter`.

Tested locally using OpenJDK 21 with Java 17 source/target settings.
