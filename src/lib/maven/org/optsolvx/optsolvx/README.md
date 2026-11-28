# Bundled OptSolvX Dependency

For now, OptSolvX is included in the project's local Maven repository. This is a temporary solution until OptSolvX is available through a public Maven repository.

## Artifact Information

| Property | Value |
|---|---|
| Group ID | `org.optsolvx` |
| Artifact ID | `optsolvx` |
| Version | `0.1.0-SNAPSHOT` |
| Classifier | `jdk8` |
| Snapshot | `0.1.0-20261128.114626-3` |
| Source repository | https://github.com/draeger-lab/OptSolvX |
| Source commit | `7339263640177b002903ab88a376b4d6be039a7c` |
| Related PR | https://github.com/draeger-lab/OptSolvX/pull/13 |

SHA-256 checksum of the bundled JAR:

`3f109d654e275d54896b64c9117f7c2d2162ea6a5b74f10e556e17e111e5818f`

## Compatibility

The bundled JAR is compiled to Java 8 bytecode and runs with the Java 17 baseline used by SBSCL. The Java version required at runtime also depends on the transitive dependencies.

## What's included

This version of OptSolvX includes several fixes and improvements to the LP solvers:

- Uses the legacy LP solver in ojAlgo 55.0.0 to work around incorrect infeasibility results.
- Adds structural presolving and adaptive variable transformations to the Commons Math backend.
- Improves the numerical stability of the Simplex algorithm through basis preservation and numerical repair mechanisms.
- Adds objective normalization and power-of-two scaling.

## Testing

| Test suite | Result |
|---|---:|
| OptSolvX unit tests | 45/45 passed |
| Configured SBSCL Maven tests | 204/204 passed |
| SBML FBC L3V1 (Commons Math) | 31/31 passed |
| SBML FBC L3V2 (Commons Math) | 34/34 passed |
| BiGG Models v1.6 (Commons Math) | 106/108 passed |

For the BiGG models, objective deviations, bound violations, and constraint violations were checked against an absolute tolerance of `1e-6`, with a timeout of 120 seconds per model.

Dependency resolution was also tested with an empty local Maven repository and strict checksum validation enabled. The resolved JAR has the same SHA-256 checksum as the JAR used for testing.

## Known Limitations

Two BiGG models still cause issues with the Commons Math backend:

- `iLB1027_lipid`: Solver failure.
- `iCHOv1`: Exceeds the timeout.

The modified Simplex implementation also relies on internal tableau structures of Apache Commons Math 3.6.1.

## Repository Integrity

The `.gitattributes` configuration prevents Git from changing the line endings of bundled Maven artifacts, metadata, and checksum files. This ensures that their checksums remain unchanged when checking out the repository.