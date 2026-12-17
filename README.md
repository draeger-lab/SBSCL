# The Systems Biology Simulation Core Library  <img align="right" src="https://draeger-lab.github.io/SBSCL/images/SCL_icon.png"> 

[![License (LGPL version 3)](https://img.shields.io/badge/license-LGPLv3.0-blue.svg?style=plastic)](http://opensource.org/licenses/LGPL-3.0)
[![Latest version](https://img.shields.io/badge/Latest_version-2.1-brightgreen.svg?style=plastic)](https://github.com/draeger-lab/SBSCL/releases/)
[![DOI](https://img.shields.io/badge/DOI-10.1093%2Fbioinformatics%2Fbtab669-blue.svg?style=plastic)](https://doi.org/10.1093/bioinformatics/btab669)
[![Maven Central](https://img.shields.io/maven-central/v/org.draegerlab/sbscl.svg?style=plastic&label=Maven%20Central)](https://search.maven.org/search?q=g:%22org.draegerlab%22%20AND%20a:%22sbscl%22)
[![Build Status](https://img.shields.io/travis/com/draeger-lab/SBSCL.svg?style=plastic)](https://travis-ci.com/draeger-lab/SBSCL)
![Lines of Code](https://img.shields.io/tokei/lines/github/draeger-lab/SBSCL?color=orange&style=plastic)
![Code Size](https://img.shields.io/github/languages/code-size/draeger-lab/SBSCL.svg?style=plastic)
![Downloads of all releases](https://img.shields.io/github/downloads/draeger-lab/SBSCL/total.svg?style=plastic)

*Authors*: [Ayush Baranwal](https://github.com/baranwalayush), [Michael Gaas](https://github.com/xts-Michi), [Arthur Neumann](https://github.com/NeumannArthur), [Taichi Araki](https://github.com/TlexCypher), [Hemil Panchiwala](https://github.com/hemilpanchiwala), [Shalin Shah](https://github.com/shalinshah1993), [Matthias König](https://github.com/matthiaskoenig), [Akira Funahashi](https://github.com/funasoul), and [Andreas Dräger](https://github.com/draeger)

*Contributors to predecessor projects:* [Roland Keller](https://github.com/RolandKeller5), [Alexander Dörr](https://github.com/a-doerr), [Richard Adams](https://github.com/otter606), Philip Stevens, Marcel Kronfeld, Sandra Saliger, Simon Schäfer, Dieudonné Motsou Wouamba, Hannes Borch, Nicolas Le Novère, Max Zwiessele

### Publications

When using SBSCL in a research work, please cite the following works:

1. Panchiwala, H.; Shah, S.; Planatscher, H.; Zakharchuk, M.; König, M.; Dräger, A. The Systems Biology Simulation Core Library. _Bioinformatics_, btab669, September 23rd 2021, 2020120296.
[![DOI](https://img.shields.io/badge/DOI-10.1093%2Fbioinformatics%2Fbtab669-blue.svg?style=plastic)](https://doi.org/10.1093/bioinformatics/btab669)
2. Keller, R.; Dörr, A.; Tabira, A.; Funahashi, A.; Ziller, M.J.; Adams, R.; Rodriguez, N.; Le Novère, N.; Hiroi, N.; Planatscher, H.; Zell A.; Dräger; A. The systems biology simulation core algorithm. BMC Syst Biol 7, 55 (2013).
[![DOI](https://img.shields.io/badge/DOI-10.1186%2F1752--0509--7--55-blue.svg?style=plastic)](https://doi.org/10.1186/1752-0509-7-55)

### Description
The Systems Biology Simulation Core Library (SBSCL) provides an efficient and exhaustive Java™ implementation of methods to interpret the content of models encoded in the Systems Biology Markup Language ([SBML](http://sbml.org)) and its numerical solution. This library is based on the [JSBML](http://sbml.org/Software/JSBML) project. It can be used on every operating system for which a Java Virtual Machine is available. Please note that this project does not contain any user interface neither a command-line interface, nor a graphical user interface. This project has been developed as a pure programming library. To support the [MIASE](http://co.mbine.org/standards/miase) effort, it understands [SED-ML](http://sed-ml.org) files. Its abstract type and interface hierarchy facilitates the implementation of further community standards, such as [CellML](https://www.cellml.org).

### Categories
Bio-Informatics, Libraries, Simulations

### Features
- Numerical simulation
- Ordinary differential equation solver
- Time-course analysis
- Application programming interface
- Systems Biology Markup Language support along with `fbc` and `comp` extensions
- Stochastic simulations support
- Simulation Experiment Description Markup Language (SED-ML) support

### Supported Packages
- Systems Biology Markup Language (L1V1 - L3V2)
- SBML models with FBC V1 and V2
- SBML models with comp extensions
- Simulation Experiment Description Markup Language (L1V3)
- COMBINE archive and OMEX format
- Tested against models from the [SBML Test Suite](https://github.com/sbmlteam/sbml-test-suite/tree/master/cases/semantic) and [BiGG models](https://github.com/matthiaskoenig/bigg-models-fba)
- All models from [Stochastic Test Suite](https://github.com/sbmlteam/sbml-test-suite/tree/master/cases/stochastic)

## Getting started

### Requirements

SBSCL requires **Java 17 or newer**. Development and testing are done with JDK 17 and more recent JDKs (e.g., JDK 22+).  
Make sure your `JAVA_HOME` points to a JDK ≥ 17 before building the project with Maven.

### For users
For an introduction on how to use this library for simulation, please refer to the [UserGuidelines.md](UserGuidelines.md) file. There you can find explanations on how to simulate different models and code snippets, including the links to the complete code examples.

### For Contributors
New contributors can refer to [CONTRIBUTING.md](CONTRIBUTING.md) which gives instruction about the build process and contribution guidelines. <br>
You can also refer to [INSTALL.md](INSTALL.md) which gives instruction to run maven build. Once a maven build is ran, the binaries will be generated in the target folder. This folder will also include a JAR files of the simulation core library to work with. 

For an introduction on how things currently work in SBSCL to simulate different models, please refer to the sequence diagrams present in the [/dev/diagrams/](https://github.com/draeger-lab/SBSCL/tree/master/dev/diagrams/) where you can understand complete workflow of the library. Once you get familiarized with how things work, please open the javadoc [homepage](https://draeger-lab.github.io/SBSCL/apidocs/overview-summary.html) where you can find the complete information about the library properly documented. For formatting the code-base, please refer to [formatting-guidelines](https://github.com/draeger-lab/SBSCL/tree/master/dev/formatting-guidelines/).

Import SBSCL into your project via Maven as follows:
```XML
<dependency>
  <groupId>org.draegerlab</groupId>
  <artifactId>sbscl</artifactId>
  <version>2.1</version>
</dependency>
```
See [Releases](https://github.com/draeger-lab/SBSCL/releases) and [Maven Central](https://search.maven.org/artifact/org.draegerlab/sbscl) for the most recent version number.

### Example Code and Demos

A [Demo Repository](https://github.com/draeger-lab/SBSCL-demo) provides a few use case examples and an exemplary [POM](https://github.com/draeger-lab/SBSCL-demo/blob/main/pom.xml) file that helps setting up the project.

Further examples can be found directly within this repository in the [Examples Package](https://github.com/draeger-lab/SBSCL/tree/master/src/main/java/org/simulator/examples), including:
* How to [run models directly from BioModels](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/org/simulator/examples/BiomodelsExample.java) database
* How to [run hierarchically structured models](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/org/simulator/examples/CompExample.java) that use the SBML extension package "comp"
* How to [listen to constraint violations](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/org/simulator/examples/ConstraintExample.java)
* How to run a [flux balance analysis](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/org/simulator/examples/FBAExample.java)
* How to work with an [OMEX archive](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/org/simulator/examples/OMEXExample.java) file
* How to execute a simulation as instructed in a [SED-ML file](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/org/simulator/examples/SEDMLExample.java)
* How to run a [dynamic simulation](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/org/simulator/examples/SimulatorExample.java)
* How to run a [stochastic simulation](https://github.com/draeger-lab/SBSCL/blob/master/src/main/java/fern/Start.java)


## Using OptSolvX (LP) in SBSCL

SBSCL integrates [OptSolvX](https://github.com/draeger-lab/OptSolvX),
a Java library for solving linear programming (LP) problems using
interchangeable solver backends.

Flux Balance Analysis (FBA) in SBSCL uses OptSolvX by default,
replacing the former SCPSolver/GLPK implementation.

### OptSolvX dependency

OptSolvX is currently bundled in the project's internal Maven
repository under `src/lib/maven`.

No separate installation of OptSolvX or native LP solvers is required
when using Apache Commons Math or ojAlgo.

Build SBSCL using Java 17 or newer:

```bash
mvn package
```

The bundled OptSolvX artifact uses the `jdk8` classifier and is
compatible with the Java 17 baseline of SBSCL.

Further information about the bundled artifact, its source version,
validation results, and known limitations can be found in the
[OptSolvX dependency documentation](src/lib/maven/org/optsolvx/optsolvx/README.md).

### Solver selection

The following LP solver backends are available:

| Backend | Configuration name | Maven profile |
|---|---|---|
| Apache Commons Math | `commons-math` (default) | None |
| ojAlgo | `ojalgo` | None |
| Gurobi | `gurobi` | `gurobi` |
| Google GLOP | `glop` | `glop` |

For each call to `FluxBalanceAnalysis.solve()`, the first non-empty
choice wins.

1. JVM property, for example `-Doptsolvx.solver=ojalgo`
2. Environment variable `OPTSOLVX_SOLVER`
3. The LP model's preferred solver, if set
4. The global OptSolvX setting, which defaults to Commons Math

OptSolvX caches its global setting. In a fresh JVM without an override
it also reads the `solver` key in `~/.optsolvx/config.properties`.
Unknown solver names raise `IllegalArgumentException`. A failed backend
is never replaced automatically.

### Optional native solver backends

Gurobi and Google GLOP require additional runtime dependencies,
which can be enabled using Maven profiles.

To enable Gurobi:

```bash
mvn -Pgurobi clean package
```

To enable Google GLOP:

```bash
mvn -Pglop clean package
```

To enable both:

```bash
mvn -Pgurobi,glop clean package
```

Select the corresponding backend at runtime using
`-Doptsolvx.solver=gurobi` or `-Doptsolvx.solver=glop`.

Gurobi requires a valid Gurobi license. Google GLOP uses
the native libraries provided by Google OR-Tools and does
not require a commercial solver license.

The Maven profiles enable the required dependencies but do not
change the default solver. When running SBSCL from an IDE,
activate the corresponding Maven profile and reload the project.

Explicitly selecting an unavailable native backend results in an
exception instead of silently switching to another solver.

See [INSTALL.md](INSTALL.md#lp-solver) for further details.

### Run the OptSolvX demo

Run `org.simulator.optsolvx.OptSolvXDemo` from your IDE.

The demo uses the global OptSolvX setting in a fresh JVM. The expected
maximum is 3.5 at x = 3 and y = 0.5. The public entry point remains
available under its original package.

### Enable debug logs

For an explicit solver choice, create the adapter with `debug = true`:

```java
LPSolverAdapter backend =
        OptSolvXConfig.resolve(lpModel, "commons-math");

LPSolverAdapter solver =
        new OptSolvXSolverAdapter(backend, true);
```

### SBML/FBC to LP bridge

`FbaToOptSolvX` translates SBML models using FBC versions 1 and 2
into linear programming problems:

- Reactions are represented as LP variables.
- Flux bounds define the variable bounds.
- Stoichiometric mass balances define equality constraints (S·v = 0).
- The active FBC objective defines the optimization direction
  and objective coefficients.

Mass balance constraints are constructed using a sparse representation
of the stoichiometric coefficients in a single pass over the reactions.
This reduces model construction overhead, particularly for large-scale
metabolic models.

Reactants contribute negative terms and products contribute positive
terms. Each species reference must resolve before boundary species are
excluded. Repeated terms are combined and empty balances (0 = 0) omitted.
The bridge retains its existing treatment of a missing `boundaryCondition`
as an internal row candidate. This does not establish SBML validity.
Validate required attributes before interpreting results.

For backward compatibility, a resolvable active FBC objective with
a defined optimization direction but no objective terms is interpreted
as a constant zero objective. A warning is logged in this case.
This compatibility behavior does not imply SBML/FBC specification
compliance. All variable bounds and mass-balance constraints remain
enforced.

The resulting LP model can be solved using any supported OptSolvX
backend without changing the SBML/FBC translation.

### Reading FBA results

The resulting LP model can be solved using any supported OptSolvX
backend without changing the SBML/FBC translation.

### Reading FBA results

Check that `solve()` returns `true` before reading fluxes. A result must
be feasible and contain a finite objective and every finite reaction flux.
Each attempt invalidates the previous result, including when selection or
execution throws. Without a current result, `getObjectiveValue()`,
`getValue(id)`, `getValues()` and `getSolution()` throw
`NullPointerException`. An unknown reaction ID also raises this exception.
A real zero flux remains zero. `getValues()` follows SBML reaction order.
`getSolution()` includes the objective keyed by `getActiveObjective()`,
which remains available independently of solver success.

### Validation

The OptSolvX integration is tested using unit tests, the official
SBML FBC Test Suite, and genome-scale metabolic models from BiGG.

All four backends have passed the 65 applicable SBML FBC test
case and version combinations in previous validation runs.

The original and optimized LP formulations have also been verified
to be structurally identical for all 108 evaluated BiGG models.

Known numerical limitations for larger metabolic models are
documented in the bundled dependency documentation.
### Comparison to Similar Libraries

To compare SBSCL to other simulation engines and to benchmark its predictions and results, a separate project, [SBSCL simulator comparison](https://github.com/matthiaskoenig/sbscl-simulator-comparison), is available.


## File structure

Just a brief explanation of the folders and files contained in this distribution.

Most importantly, see 
 * the [`INSTALL.md`](INSTALL.md) file for instruction to run maven build
 * the docs folder containing an exhaustive documentation under apidocs

The package structure in more detail:
```
 /
 |- dev                 -> Contains the diagrams and fomatting-guidelines for the developers
 |- docs                -> Contains code for the maven built website
 |- modules             -> Contains the code for support of cellDesigner and cytoscape in FERN
 |- src                 -> The main source folder containing all the code and test files
    |- assembly         -> assembly files for maven plugins
    |- lib              -> 3rd party libraries needed for compilation and execution
    |- main             -> Core java files of simulation library
    |- test             -> JUnit test files along with resources required
    |- site             -> Contains markup files, old javadoc, site.xml and other website 
                            resources 
 |- CONTRIBUTING.md     -> Contains the guidelines and instructions for new contributors
 |- INSTALL.md          -> Contains the instruction to run maven build
 |- LICENSE.txt         -> the license, under which this project is distributed
 |- pom.xml             -> Maven file for building the project
 |- README.md           -> this file
 |- UserGuidelines.md   -> Contains the guidelines for using the features of library
```

## Troubleshooting

Please e-mail any bugs, problems, suggestions, or issues regarding this library to the bug tracker at https://github.com/draeger-lab/SBSCL/issues

### Note on XML parsers (JDK ≥ 17)

SBSCL excludes legacy `xercesImpl`, `xml-apis`, and `xalan` (pulled transitively by `jlibsedml`) to avoid JAXP compatibility issues on modern JDKs (e.g., an `AbstractMethodError` during Log4j2 XML configuration).  
If you rely on specific Xerces/Xalan features, please open an issue so we can provide an opt-in solution

## Licensing terms

This file is part of Simulation Core Library, a Java-based library for efficient numerical simulation of biological models.

Copyright (C) 2007 jointly held by the individual authors.

This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation. A copy of the license agreement is provided in the file named [LICENSE.txt](LICENSE.txt) included with this software distribution and also available online as http://www.gnu.org/licenses/lgpl-3.0-standalone.html.

Please cite the original work and the authors when using this program. See the [project homepage](https://draeger-lab.github.io/SBSCL/) for details.
