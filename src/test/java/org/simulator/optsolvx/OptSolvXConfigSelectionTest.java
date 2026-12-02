package org.simulator.optsolvx;

import org.junit.jupiter.api.Test;
import org.optsolvx.model.AbstractLPModel;
import org.optsolvx.solver.LPSolverAdapter;
import org.optsolvx.solver.OptSolvXConfig;

import static org.junit.jupiter.api.Assertions.*;

public class OptSolvXConfigSelectionTest {

    @Test
    public void unknown_solver_name_throws_exception() {
        AbstractLPModel lp = new AbstractLPModel();
        lp.addVariable("x", 0.0d, 1.0d);
        lp.build();

        assertThrows(IllegalArgumentException.class,
                () -> OptSolvXConfig.resolve(lp, "does-not-exist"));
    }

    @Test
    public void resolves_oj_alias_to_ojalgo() {
        AbstractLPModel lp = new AbstractLPModel();
        lp.addVariable("x", 0.0d, 1.0d);
        lp.build();

        LPSolverAdapter backend = OptSolvXConfig.resolve(lp, "oj");

        assertNotNull(backend);
        assertEquals("OjAlgoSolver", backend.getClass().getSimpleName());
    }

    @Test
    public void resolves_explicit_commons_math_backend() {
        AbstractLPModel lp = new AbstractLPModel();
        lp.addVariable("x", 0.0d, 1.0d);
        lp.build();

        LPSolverAdapter backend =
                OptSolvXConfig.resolve(lp, "commons-math");

        assertNotNull(backend);
        assertEquals("CommonsMathSolver",
                backend.getClass().getSimpleName());
    }

    @Test
    public void resolves_gurobi_or_reports_missing_dependency() {
        verifyOptionalBackend(
                "gurobi",
                "GurobiSolver",
                "com.gurobi.gurobi.GRBModel",
                "com.gurobi:gurobi");
    }

    @Test
    public void resolves_glop_or_reports_missing_dependency() {
        verifyOptionalBackend(
                "glop",
                "GlopSolver",
                "com.google.ortools.linearsolver.MPSolver",
                "com.google.ortools:ortools-java");
    }

    private void verifyOptionalBackend(
            String solver,
            String expectedBackend,
            String dependencyClass,
            String dependencyName) {

        AbstractLPModel lp = new AbstractLPModel();
        lp.addVariable("x", 0.0d, 1.0d);
        lp.build();

        try {
            Class.forName(
                    dependencyClass,
                    false,
                    getClass().getClassLoader());

        } catch (ClassNotFoundException e) {
            IllegalStateException exception = assertThrows(
                    IllegalStateException.class,
                    () -> OptSolvXConfig.resolve(lp, solver));

            assertTrue(exception.getMessage().contains(dependencyName));
            return;
        }

        LPSolverAdapter backend = OptSolvXConfig.resolve(lp, solver);

        assertNotNull(backend);
        assertEquals(
                expectedBackend,
                backend.getClass().getSimpleName());
    }
}
