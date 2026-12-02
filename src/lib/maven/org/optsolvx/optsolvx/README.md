# Bundled OptSolvX Dependency

OptSolvX is currently bundled with SBSCL through an in-project
Maven repository. This is a temporary solution until OptSolvX
becomes available through a public Maven repository.

## Artifact Information

| Property | Value |
|---|---|
| Group ID | `org.optsolvx` |
| Artifact ID | `optsolvx` |
| Version | `0.1.0-SNAPSHOT` |
| Classifier | `jdk8` |
| Snapshot | `0.1.0-20261202.134704-5` |
| Source repository | https://github.com/draeger-lab/OptSolvX |
| Source branch | `feat/glop-backend` |
| Source commit | `798a5dfab812366bdeaadaffc39d53359ab5f11f` |
| Commons Math commit | `7339263` |
| ojAlgo commit | `abcaa57` |
| Gurobi commit | `c920bf7` |
| Initial GLOP commit | `d516e28` |
| Adaptive GLOP commit | `798a5df` |

SHA-256 checksum of the bundled JAR:

`6dd21d34d7a6006d00bb62bcf651b2c5bb99c62fd328d4fbf65cf240b9957ebf`

The bundled JAR is identical to the validated adaptive GLOP
artifact. The accompanying POM has been normalized for whitespace.

## Compatibility

The bundled OptSolvX JAR is compiled to Java 8 bytecode and
has been tested with Java 17, the current baseline for SBSCL.

OptSolvX itself uses Java 22 as its default build target.

Runtime compatibility also depends on the Java and platform
requirements of the selected backend and its dependencies.

## Supported Backends

| Backend | Version | Configuration name | Maven profile |
|---|---|---|---|
| Apache Commons Math | 3.6.1 | `commons-math` | None |
| ojAlgo | 55.0.0 | `ojalgo` | None |
| Gurobi | 13.0.3 | `gurobi` | `gurobi` |
| Google GLOP (OR-Tools) | 9.14.6206 | `glop` | `glop` |

Apache Commons Math remains the default LP solver in SBSCL.

Gurobi and Google GLOP are optional backends. Their runtime
dependencies are not included in the default Maven configuration.

## Backend Implementations

### Apache Commons Math

- Structural presolving and adaptive variable transformations.
- Improved numerical stability through basis preservation
  and numerical repair.
- Objective normalization and power-of-two scaling.
- Independent validation of variable bounds and linear constraints.

### ojAlgo

- Tries the newer LP solver in ojAlgo 55.0.0 first and falls
  back to the legacy LP solver when necessary.
- Rebuilds the optimization model for each solver attempt.
- Independently validates variable bounds and linear constraints.
- Rejects invalid, incomplete, or non-finite solutions.
- Recalculates the objective value using the original coefficients.

### Gurobi

- Integrates Gurobi as an optional native LP solver backend.
- Normalizes small constraint and objective coefficients.
- Independently validates returned solutions.
- Handles missing runtime dependencies and licensing errors.
- Requires a valid Gurobi license.

### Google GLOP

- Integrates the GLOP linear programming solver from Google OR-Tools.
- Normalizes small constraint and objective coefficients.
- Independently validates returned solutions.
- Retries optimization with presolve disabled if the initial
  solver attempt returns `ABNORMAL`.
- Rebuilds the LP for the second solver attempt.
- Does not require a commercial solver license.

The adaptive strategies in ojAlgo and GLOP operate within their
respective backends. They do not switch to a different
OptSolvX backend.

## SBSCL Integration

The SBML/FBC-to-LP bridge constructs sparse mass balance
constraints in a single pass over the reactions.

The original and optimized LP formulations were verified
to be structurally identical for all 108 evaluated BiGG models.

All four backends use the same SBML/FBC translation and
the existing Flux Balance Analysis API.

## Testing

### Unit and Integration Tests

| Test suite | Result |
|---|---:|
| OptSolvX tests with native backends enabled | 109/109 passed |
| OptSolvX default tests | 66 passed, 43 skipped |
| SBSCL default Maven tests | 210 passed, 2 skipped |
| SBSCL Maven tests with native backends enabled | 212/212 passed |

The SBSCL tests were executed using the regular Maven build
without experimental classpath overlays.

### SBML FBC Test Suite

| Backend | L3V1 | L3V2 | Total |
|---|---:|---:|---:|
| Apache Commons Math | 31/31 | 34/34 | 65/65 |
| ojAlgo | 31/31 | 34/34 | 65/65 |
| Gurobi | 31/31 | 34/34 | 65/65 |
| Google GLOP | 31/31 | 34/34 | 65/65 |
| **Total** | **124/124** | **136/136** | **260/260** |

The final regression was performed using Java 17 and the
regular Maven-resolved runtime classpaths.

Simulation results were compared against the reference CSV
files using the absolute and relative tolerances defined
in the individual SBML Test Suite settings files.

The selected backend was verified for each test run.

### BiGG Models v1.6

The final benchmark configurations were evaluated using
108 genome-scale metabolic models, three warm-up runs,
and five measured repetitions per model and backend.

The absolute objective validation tolerance was `1e-6`.

| Backend | Correct measured runs | Expected runs | Models with all five runs correct |
|---|---:|---:|---:|
| Apache Commons Math | 521 | 540 | 104/108 |
| ojAlgo | 495 | 540 | 99/108 |
| Gurobi | 540 | 540 | 108/108 |
| Google GLOP | 540 | 540 | 108/108 |

These results originate from the dedicated Windows benchmark
campaigns using the optimized SBSCL bridge and the corresponding
validated OptSolvX artifacts.

The benchmark campaigns did not all use the same OptSolvX JAR.
Their individual artifacts and configurations were recorded
separately for reproducibility.

The final FBC regression and the SBSCL integration tests use
the bundled artifact documented above.

## Optional Backend Configuration

Build SBSCL with the desired native backend dependencies:

```bash
mvn -Pgurobi clean package
mvn -Pglop clean package
mvn -Pgurobi,glop clean package
```

Select the backend using the JVM system property
`optsolvx.solver` or the environment variable `OPTSOLVX_SOLVER`.

Explicitly selecting an unavailable native backend raises
an exception instead of silently switching to another solver.

The optional Maven profiles do not change the default backend.

## Known Limitations

- Apache Commons Math and ojAlgo still encounter numerical
  difficulties or timeouts for some genome-scale metabolic models.
- Independent feasibility validation does not independently
  prove global optimality.
- Apache Commons Math relies on internal implementation details
  of the Simplex algorithm in Commons Math 3.6.1.
- Gurobi requires a valid license and compatible native libraries.
- Google GLOP requires compatible OR-Tools native libraries.
- Initializing native libraries may introduce significant startup
  overhead, particularly for GLOP in a newly started JVM.
- Warmed-up benchmark measurements do not represent the complete
  cold-start execution time.
- Successful validation of the evaluated models does not guarantee
  numerical correctness for all possible LP problems.

## Further Information

- [OptSolvX source repository](https://github.com/draeger-lab/OptSolvX)
- [Gurobi documentation](https://docs.gurobi.com/)
- [Google OR-Tools](https://developers.google.com/optimization)