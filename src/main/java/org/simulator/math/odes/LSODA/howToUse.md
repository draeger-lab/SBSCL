## How to Use `LSODAIntegrator` in SBSCL

`LSODAIntegrator` (KiSAO term `KISAO:0000088`) automatically switches between non-stiff (Adams) and stiff (BDF) multistep methods. It extends `AdaptiveStepsizeIntegrator` (and `AbstractDESSolver`), so it works with both SBML models via `SBMLinterpreter` and custom `FirstOrderDifferentialEquations` systems.

A complete runnable example is available in `src/main/java/org/simulator/examples/LSODAExample.java`.

Because `pom.xml` excludes `org/simulator/examples/**` from Maven compilation, compile and run it directly:

**Linux / macOS:**
```bash
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/cp.txt
mkdir -p target/examples-classes
javac -d target/examples-classes -cp "target/classes:$(cat target/cp.txt)" \
  src/main/java/org/simulator/examples/LSODAExample.java
java -cp "target/examples-classes:target/classes:$(cat target/cp.txt)" \
  org.simulator.examples.LSODAExample src/test/resources/sbml/00001/00001-sbml-l3v1.xml 5.0 0.5
```

**Windows (PowerShell):**
```powershell
mvn -q compile dependency:build-classpath "-Dmdep.outputFile=target/cp.txt"
$cp = "target/classes;" + (Get-Content target/cp.txt -Raw).Trim()
New-Item -ItemType Directory -Force target/examples-classes | Out-Null
javac -d target/examples-classes -cp $cp src/main/java/org/simulator/examples/LSODAExample.java
java -cp "target/examples-classes;$cp" org.simulator.examples.LSODAExample src/test/resources/sbml/00001/00001-sbml-l3v1.xml 5.0 0.5
```

---

### 1. Usage with SBML Models

```java
import java.io.File;
import org.sbml.jsbml.Model;
import org.sbml.jsbml.SBMLReader;
import org.simulator.math.odes.LSODA.LSODAIntegrator;
import org.simulator.math.odes.MultiTable;
import org.simulator.sbml.SBMLinterpreter;

// Parse SBML model
Model model = new SBMLReader().readSBML(new File("model.xml")).getModel();
SBMLinterpreter interpreter = new SBMLinterpreter(model);

// Initialize solver with tolerances and step size
double relTol = 1e-8;
double absTol = 1e-10;
LSODAIntegrator solver = new LSODAIntegrator(relTol, absTol);
solver.setStepSize(0.1);

// Define output time points for simulation
double[] timePoints = {0.0, 0.1, 0.2, 0.3, 0.5};

// Solve the model
MultiTable solution = solver.solve(interpreter, interpreter.getInitialValues(), timePoints);
if (solver.isUnstable()) {
  throw new IllegalStateException("LSODA integration reported instability.");
}
```

#### Tolerance Configuration Options

- **Default tolerances:**
  ```java
  // Uses relTol = 1e-6 and scales absTol = 1e-12 by |y0[i]| for non-zero initial states
  // (using 1e-12 directly when y0[i] == 0).
  LSODAIntegrator solver = new LSODAIntegrator();
  ```

- **Scalar tolerances for all state variables:**
  ```java
  LSODAIntegrator solver = new LSODAIntegrator(1e-8, 1e-10);
  ```

- **Component-specific tolerance vectors:**
  ```java
  double[] relTol = {1e-8, 1e-8, 1e-10};
  double[] absTol = {1e-10, 1e-10, 1e-12};
  LSODAIntegrator solver = new LSODAIntegrator(relTol, absTol);
  ```

- **Using setters after construction (scalar values):**
  ```java
  LSODAIntegrator solver = new LSODAIntegrator();
  solver.setRelTol(1e-8);
  solver.setAbsTol(1e-10);
  ```

> **Note:** `solve()` is overloaded on `AbstractDESSolver` (supporting `timeStart`/`timeEnd`, explicit `timePoints`, and `PropertyChangeListener` callbacks) and throws `DerivativeException`.

---

### 2. Usage with Direct ODE Systems

You can also drive `LSODAIntegrator` directly with any Apache Commons Math `FirstOrderDifferentialEquations` implementation.

```java
import org.apache.commons.math.ode.DerivativeException;
import org.apache.commons.math.ode.FirstOrderDifferentialEquations;
import org.simulator.math.odes.LSODA.LSODAIntegrator;

// Define a custom ODE system: dy/dt = -0.5 * y
FirstOrderDifferentialEquations system = new FirstOrderDifferentialEquations() {
  @Override
  public int getDimension() {
    return 1;
  }

  @Override
  public void computeDerivatives(double t, double[] y, double[] yDot) throws DerivativeException {
    yDot[0] = -0.5 * y[0];
  }
};

// Initialize and prepare solver
LSODAIntegrator solver = new LSODAIntegrator(1e-8, 1e-10);
// Arguments: system, ixpr (0=quiet, 1=verbose), itask (1=normal), istate (1=start)
solver.prepare(system, 0, 1, 1);

// Integrate from t = 0.0 to t = 2.0
double[] y = {1.0};
double[] t = {0.0};
double tOut = 2.0;

int flag = solver.lsoda(y, t, tOut);
if (flag == 2) {
  double[] result = solver.getResult();
}
```

#### `prepare(...)` Overloads & Parameters

- `prepare(FirstOrderDifferentialEquations system, int ixpr, int itask, int state)` *(default `mxstep = 500`)*
- `prepare(FirstOrderDifferentialEquations system, int ixpr, int itask, int state, int mxstep)`
- `prepare(FirstOrderDifferentialEquations system, double hmin, double hmax, int ixpr, int itask, int state)`
- `prepare(FirstOrderDifferentialEquations system, double hmin, double hmax, int ixpr, int itask, int state, int mxstep)`

Parameter summary:
- `hmin` / `hmax`: Minimum and maximum internal step sizes.
- `ixpr`: Print method-switch diagnostic messages (`1` = enabled, `0` = disabled).
- `itask`:
    - `1`: Normal computation of output values at `tout`.
    - `2`: Take one internal step only and return.
    - `3`: Stop at the first internal mesh point at or beyond `tout` and return.
    - `4`: Normal computation at `tout` without overshooting `tcrit`.
    - `5`: Take one internal step without overshooting `tcrit`.
- `state` (`istate`):
    - `1`: Fresh start from initial conditions.
    - `2`: Continuation from the previous successful call (returned by `lsoda(...)` on success).
- `mxstep`: Maximum number of internal steps per call (default `500`).

---

### 3. Low-Level Configuration (`LSODAContext` & `LSODAOptions`)

For fine-grained control over solver internals, configure `LSODAContext` and `LSODAOptions` directly:

```java
LSODAOptions opt = new LSODAOptions();
opt.setIxpr(0);
opt.setItask(1);
opt.setAtol(new double[] {1e-12});
opt.setRtol(new double[] {1e-8});

LSODAContext ctx = new LSODAContext();
ctx.setNeq(system.getDimension());
ctx.setOdeSystem(system);
ctx.setState(1);

LSODAIntegrator solver = new LSODAIntegrator();
solver.lsodaPrepare(ctx, opt);

int flag = solver.lsoda(ctx, y, t, tOut);
if (flag == 2) {
  double[] result = solver.getResult();
}
```

You can also inspect internal solver state at any time via:

```java
LSODAContext context = solver.getContext();
LSODAOptions options = context.getOpt();
LSODACommon common = context.getCommon();
```
This is especially useful for debugging or research purposes where inspecting or adjusting the internals is required.

### Notes
- `LSODAIntegrator` extends `AdaptiveStepsizeIntegrator` (and `AbstractDESSolver`), so it fits seamlessly into the SBSCL framework.
- Supports both SBML-based biological systems and custom ODEs.
- Offers flexible tolerance and configuration options.