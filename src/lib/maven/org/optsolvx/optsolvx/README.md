# Bundled OptSolvX Dependency

OptSolvX is currently bundled with SBSCL through an in-project Maven repository. This is a temporary solution until OptSolvX becomes available through a public Maven repository.

## Artifact Information

| Property | Value |
|---|---|
| Group ID | `org.optsolvx` |
| Artifact ID | `optsolvx` |
| Version | `0.1.0-SNAPSHOT` |
| Classifier | `jdk8` |
| Snapshot | `0.1.0-20261128.172148-4` |
| Source repository | https://github.com/draeger-lab/OptSolvX |
| Source branch | `integration/stabilized-lp-backends` |
| Source commit | `64f74dbb75c42ef614b3229f33fb28a9f922c317` |
| Commons Math commit | `7339263` |
| ojAlgo commit | `abcaa57` |

SHA-256 checksum of the bundled JAR:

`a797941d2f445ccce86e05eaec2dac3e06cc608ceef7d7205eb2a7ebfbdd3592`

## Compatibility

The bundled JAR is compiled to Java 8 bytecode and has been tested with Java 17, which is the current baseline for SBSCL. Runtime compatibility also depends on the Java requirements of the transitive dependencies.

## What's included

This version combines the fixes and numerical improvements made to both LP solver backends in OptSolvX.

### Apache Commons Math

- Structural presolving and adaptive variable transformations.
- Improved numerical stability of the Simplex algorithm through basis preservation and numerical repair.
- Objective normalization and power-of-two scaling.
- Independent checks of variable bounds and linear constraints.

### ojAlgo

- Tries the newer LP solver in ojAlgo 55.0.0 first and falls back to the legacy solver when necessary.
- Checks variable bounds and linear constraints independently of the solver.
- Rejects invalid, incomplete, or non-finite solutions.
- Recalculates the objective value using the original objective coefficients.

Commons Math remains the default LP solver in SBSCL.

## Testing

| Test suite | Result |
|---|---:|
| OptSolvX unit tests | 55/55 passed |
| Configured SBSCL Maven tests | 204/204 passed |
| SBML FBC L3V1 (Commons Math) | 31/31 passed |
| SBML FBC L3V2 (Commons Math) | 34/34 passed |
| SBML FBC L3V1 (ojAlgo) | 31/31 passed |
| SBML FBC L3V2 (ojAlgo) | 34/34 passed |
| BiGG Models v1.6 (Commons Math) | 106/108 passed |
| BiGG Models v1.6 (ojAlgo) | 99/108 passed |

Both backends were tested separately against the BiGG models using Java 17, with one run per model, an absolute objective tolerance of `1e-6`, and a timeout of 120 seconds per model.

The compiled solver implementations and shared classes in the combined JAR were also compared with those from the previously tested artifacts. They are byte-identical.

To verify dependency resolution, Maven was run with an empty local repository and strict checksum validation enabled. The resolved OptSolvX JAR matches the expected SHA-256 checksum, and none of the other resolved runtime dependencies have changed.

## Known Limitations

Two BiGG models still cause issues with the Commons Math backend:

- `iLB1027_lipid`: Solver failure.
- `iCHOv1`: Exceeds the timeout.

With ojAlgo, nine cases remain unresolved: three objective mismatches, four solver failures, and two timeouts.

Although both backends now check whether a returned solution is feasible, these checks do not prove optimality. A feasible but suboptimal solution may still be accepted if the backend incorrectly reports it as optimal.

The modified Commons Math Simplex implementation also relies on internal tableau structures of Apache Commons Math 3.6.1.

## Repository Integrity

The `.gitattributes` file prevents Git from modifying the line endings of bundled Maven artifacts, metadata, and checksum files. This avoids checksum mismatches when checking out the repository on different platforms.
