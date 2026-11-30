# Geometry-dependent arithmetic ceilings

The research profile uses positive values 1 through n, exact arithmetic and the existing maximum displayed generated clue of **9,999**. On 11×11 the domain is 1–11. The approved at-most-two-occurrences limit applies to the construction tuple only. A public cage relation in G, I and J applies disclosed rules and can contain tuples that were ineligible for construction.

## Deriving the limits

For a cage of k fixed positions, construct the bipartite graph whose vertices are its occupied rows and columns and whose edges are its cells. Equal values occupy a matching of these edges since no two can be in one row or column. If the maximum matching size is m, a construction digit may occupy at most r = min(2, m) positions. Ignoring compatibility between distinct digits gives an upper bound: take the top k elements of the multiset containing r copies of each allowed digit. The sum and product of those elements bound every feasible construction tuple. If k exceeds rn, the relaxed capacity is insufficient. Otherwise the bound can be loose because several repeated digits may require matchings that cannot coexist. An exact local maximum requires the joint positional relation.

| Operator | Mathematical ceiling or condition |
|---|---|
| Singleton | One digit, at most n. |
| Addition | Sum of the top k relaxed elements is a safe bound. Exact per-shape optimization may lower it. |
| Multiplication | Product of the top k relaxed elements is a safe bound. Exact per-shape optimization may lower it. |
| Subtraction | Exactly two values, absolute difference at most n−1. |
| Division | Exactly two positive values with a nonzero divisor and an exact integer quotient at most n. |

The effective ceiling is the minimum of the approved display cap and any proven operator/shape upper bound. A safe upper bound permits pruning above it. It does not show that any particular target at or below it is attainable. In D, the selected witness tuple determines the only target for a given operation. E can change that pair by selecting another feasible operation. It cannot arbitrarily lower a target and retain the same operation and witness tuple. For positive multiplication only, a bounded accumulator can reject a next factor d when the current product exceeds floor(cap/d). Use exact or checked wide arithmetic before any narrowing. Zero and signed domains need separate proofs and authorization.

## Five cells on 11×11

With the repeat cap, the five largest entries in the relaxed multiset are 11, 11, 10, 10 and 9. The exact relaxed product is **11² × 10² × 9 = 108,900**, and the sum is **51**.

The product is attainable on a connected five-cell cage in a full Latin witness. The path uses zero-based cells (0,0), (0,1), (1,1), (1,2), (2,2). The two instances of 11 and the two instances of 10 each occupy distinct rows and columns.

| Cell row | Column 0 | Column 1 | Column 2 |
|---|---:|---:|---:|
| 0 | 11 | 10 | |
| 1 | | 11 | 10 |
| 2 | | | 9 |

To embed this cage in an 11×11 Latin square, give the first three rows residue labels 0, 1, 4 and the first three columns labels 0, 10, 9. Complete each axis with the unused residues modulo 11. At each cell, add the row and column labels modulo 11 and apply a bijection from residues to digits sending 0 to 11, 10 to 10 and 2 to 9. Every row and column contains each digit exactly once. This constructs a valid numerical witness for the bound. It does not certify a complete playable partition, displayed multiplication clue, uniqueness or deductive solvability.

A straight five-cell cage uses five distinct digits, so its ceilings are 45 and 55,440. A shape that contains four cells in one row or column and one extra cell has maxima 49 and 87,120. The line uses distinct 11, 10, 9 and 8, and the extra cell can be assigned 11 by placing the line’s 11 away from its attaching position. The display cap remains 9,999 for all these examples. For the 108,900 witness, multiplication is excluded from its construction choices. Addition gives 51 and is eligible if the profile permits it.

## Independent finite check

An offline enumeration grew fixed connected shapes from a singleton, normalized translations while keeping rotations and reflections, and enumerated ordered digit assignments. It enforced row/column distinctness and the construction cap. It visited **5,664,780 eligible ordered local tuples** across all 63 fixed five-cell orientations and found the following maxima.

| Largest occupied line | Fixed orientations | Exact maximum local sum | Exact maximum local product |
|---|---:|---:|---:|
| 5 cells | 2 | 45 | 55,440 |
| 4 cells | 16 | 49 | 87,120 |
| At most 3 cells | 45 | 51 | 108,900 |

The enumeration checks local extrema. The explicit witness above separately checks that the global maximum appears in a full Latin square. The checker also verifies all six orders of 4 × 5 × 10 and the hidden-operator example in the [analysis](THEORETICAL-ANALYSIS.md#adaptive-allocation-and-causal-diagnostics). No measured generator distribution, runtime budget, or release cap follows from these results.

### Reproduce the bounded check

The following standalone Python calculation uses no Salīre generator or puzzle-solving code.

```python
from collections import Counter
from itertools import permutations
from math import prod

N = 11
K = 5
def normalize(cells):
    top = min(r for r, c in cells)
    left = min(c for r, c in cells)
    return tuple(sorted((r-top,c-left) for r,c in cells))

def shapes():
    current = {((0, 0),)}
    for size in range(2, K + 1):
        expanded = set()
        for shape in current:
            for row, col in shape:
                neighbors = ((row - 1, col), (row + 1, col), (row, col - 1), (row, col + 1))
                for neighbor in neighbors:
                    if neighbor not in shape:
                        expanded.add(normalize((*shape, neighbor)))
        assert len(expanded) == (1, 2, 6, 19, 63)[size - 1]
        current = expanded
    return current

def maxima(shape):
    row_used = [set() for _ in range(K)]
    col_used = [set() for _ in range(K)]
    counts = [0]*(N+1)
    highest_product = highest_sum = examined = 0
    def visit(index, total, product):
        nonlocal highest_product, highest_sum, examined
        if index == K:
            examined += 1
            highest_sum = max(highest_sum, total)
            highest_product = max(highest_product, product)
            return
        r,c = shape[index]
        for digit in range(1, N+1):
            if digit in row_used[r] or digit in col_used[c] or counts[digit] == 2:
                continue
            row_used[r].add(digit)
            col_used[c].add(digit)
            counts[digit] += 1
            visit(index+1, total+digit, product*digit)
            counts[digit] -= 1
            col_used[c].remove(digit)
            row_used[r].remove(digit)
    visit(0,0,1)
    return highest_sum,highest_product,examined

hist = Counter()
total_examined = 0
records = {}
for s in sorted(shapes()):
    mx_sum,mx_prod,n = maxima(s)
    hist[mx_sum,mx_prod] += 1
    total_examined += n
    records[s] = (mx_sum,mx_prod)
    longest = max(max(Counter(r for r, _ in s).values()),
                  max(Counter(c for _, c in s).values()))
    assert (mx_sum, mx_prod) == {5: (45, 55440), 4: (49, 87120)}.get(longest, (51, 108900))
assert hist == {(45, 55440): 2, (49, 87120): 16, (51, 108900): 45}
assert total_examined == 5664780
print('fixed pentominoes',sum(hist.values()),'eligible ordered local assignments',total_examined)
for levels, n in sorted(hist.items()):
    print(*levels, n)
stair = ((0,0),(0,1),(1,1),(1,2),(2,2))
line = tuple((0,i) for i in range(5))
assert records[stair] == (51,108900) and records[line] == (45,55440)
rows = [0,1,4] + [i for i in range(N) if i not in (0,1,4)]
cols = [0,10,9] + [i for i in range(N) if i not in (0,10,9)]
digits_by_residue = {0:11,10:10,2:9}
digits_by_residue.update(zip([i for i in range(N) if i not in digits_by_residue], range(1,9)))
grid = [[digits_by_residue[(row+col)%N] for col in cols] for row in rows]
assert all(set(row)==set(range(1,N+1)) for row in grid)
assert all(set(col)==set(range(1,N+1)) for col in zip(*grid))
assert tuple(grid[r][c] for r,c in stair) == (11,10,11,10,9)
assert {prod(t) for t in permutations((4,5,10))} == {200}
def binary_hidden(a,b):
    high, low = max(a,b),min(a,b)
    return {a+b,a*b,high-low} | ({high//low} if high % low == 0 else set())
assert {3, 4} <= binary_hidden(1, 3) and {3, 4} <= binary_hidden(1, 4)

# Visible subtraction 1 and division 2 both admit (1, 2).
# Their other supported pairs are not nested.
def visible_subtraction_one(a, b):
    return abs(a - b) == 1

def visible_division_two(a, b):
    return max(a, b) == 2 * min(a, b)

assert visible_subtraction_one(1, 2) and visible_division_two(1, 2)
assert visible_subtraction_one(2, 3) and not visible_division_two(2, 3)
assert visible_division_two(2, 4) and not visible_subtraction_one(2, 4)
print('full Latin witness, 4×5×10 permutations and hidden-operator regression checked')
```
