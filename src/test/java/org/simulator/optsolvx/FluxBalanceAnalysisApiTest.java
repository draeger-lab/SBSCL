package org.simulator.optsolvx;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.optsolvx.model.OptimizationDirection;
import org.optsolvx.solver.LPSolution;
import org.optsolvx.solver.OptSolvXConfig;
import org.optsolvx.solver.SolverRegistry;
import org.sbml.jsbml.SBMLDocument;
import org.sbml.jsbml.SBMLReader;
import org.sbml.jsbml.ext.fbc.FBCModelPlugin;
import org.sbml.jsbml.ext.fbc.FBCReactionPlugin;
import org.sbml.jsbml.ext.fbc.Objective;
import org.simulator.fba.FluxBalanceAnalysis;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ResourceLock(Resources.SYSTEM_PROPERTIES)
class FluxBalanceAnalysisApiTest {

    private final String previous = System.getProperty(OptSolvXConfig.PROP);

    @AfterEach
    void restoreSelection() {
        if (previous == null) {
            System.clearProperty(OptSolvXConfig.PROP);
        } else {
            System.setProperty(OptSolvXConfig.PROP, previous);
        }
    }

    private static void assertUnavailable(FluxBalanceAnalysis fba) {
        assertThrows(NullPointerException.class, fba::getObjectiveValue);
        assertThrows(NullPointerException.class, () -> fba.getValue("R_out"));
        assertThrows(NullPointerException.class, fba::getValues);
        assertThrows(NullPointerException.class, fba::getSolution);
        assertEquals("obj", fba.getActiveObjective());
    }

    @Test
    void failedResolutionDiscardsPreviousSolution() throws Exception {
        FluxBalanceAnalysis fba = new FluxBalanceAnalysis(document());
        assertUnavailable(fba);
        System.setProperty(OptSolvXConfig.PROP, "cm");
        assertTrue(fba.solve());
        assertArrayEquals(new double[]{10d, 10d, 0d}, fba.getValues(), 1e-6d);
        assertEquals(10d, fba.getSolution().get("obj"), 1e-6d);
        System.setProperty(OptSolvXConfig.PROP, "missing-backend");
        assertThrows(IllegalArgumentException.class, fba::solve);
        assertUnavailable(fba);
    }

    @Test
    void infeasibleCommonsMathResultHasNoReadablePlaceholders() throws Exception {
        SBMLDocument doc = document();
        var out = doc.getModel().getReaction("R_out");
        out.getReactant(0).setStoichiometry(2d);
        var bounds = (FBCReactionPlugin) out.getPlugin("fbc");
        bounds.setLowerFluxBound("ub");
        System.setProperty(OptSolvXConfig.PROP, "commons-math");
        FluxBalanceAnalysis fba = new FluxBalanceAnalysis(doc);
        assertFalse(fba.solve());
        assertUnavailable(fba);
    }

    @Test
    void onlyPublishCompleteFiniteResultsAndSnapshotTheirFluxes() throws Exception {
        FluxBalanceAnalysis fba = new FluxBalanceAnalysis(document());
        var values = new HashMap<>(Map.of("R_in", 2d, "R_out", 2d, "R_zero", 0d));
        String name = "sbscl-result-test";
        System.setProperty(OptSolvXConfig.PROP, name);
        SolverRegistry.register(name, () -> model -> new LPSolution(values, 2d, true));
        assertTrue(fba.solve());
        values.remove("R_zero");
        assertEquals(0d, fba.getValue("R_zero"));
        assertFalse(fba.solve());
        assertUnavailable(fba);
        for (Double bad : new Double[]{null, Double.NaN, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY}) {
            values.put("R_zero", bad);
            assertFalse(fba.solve());
            assertUnavailable(fba);
        }
        values.put("R_zero", 0d);
        SolverRegistry.register(name, () -> model -> new LPSolution(values, Double.NaN, true));
        assertFalse(fba.solve());
        SolverRegistry.register(name, () -> model -> null);
        assertFalse(fba.solve());
        SolverRegistry.register(name, () -> model -> new LPSolution(null, 2d, true));
        assertFalse(fba.solve());
        assertUnavailable(fba);
    }

    @Test
    void throwingBackendDiscardsPreviousSolution() throws Exception {
        FluxBalanceAnalysis fba = new FluxBalanceAnalysis(document());
        System.setProperty(OptSolvXConfig.PROP, "oj");
        assertTrue(fba.solve());
        SolverRegistry.register("sbscl-exception-test", () -> model -> {
            throw new IllegalStateException("Backend unavailable");
        });
        System.setProperty(OptSolvXConfig.PROP, "sbscl-exception-test");
        assertThrows(IllegalStateException.class, fba::solve);
        assertUnavailable(fba);
    }

    @Test
    void activeMinimizationUsesBothSignedTerms() throws Exception {
        SBMLDocument doc = document();
        var plugin = (FBCModelPlugin) doc.getModel().getPlugin("fbc");
        var objective = plugin.getActiveObjectiveInstance();
        objective.setType(Objective.Type.MINIMIZE);
        var term = objective.createFluxObjective();
        term.setReaction("R_in");
        term.setCoefficient(-2d);
        var lp = FbaToOptSolvX.fromSBML(doc);
        assertEquals(OptimizationDirection.MINIMIZE, lp.getDirection());
        assertEquals(Map.of("R_in", -2d, "R_out", 1d), lp.getObjectiveCoefficients());
    }


    @Test
    void missingBoundValueRequiresAnAssignment() throws Exception {
        SBMLDocument doc = document();
        var model = doc.getModel();
        model.getParameter("ub").unsetValue();
        assertThrows(IllegalArgumentException.class, () -> FbaToOptSolvX.fromSBML(doc));
        var assignment = model.createInitialAssignment();
        assignment.setSymbol("ub");
        assignment.setMath(new org.sbml.jsbml.ASTNode(7d));
        assertEquals(7d, FbaToOptSolvX.fromSBML(doc).getVariables().get(0).getUpperBound());
    }

    @Test
    void emptyActiveObjectiveRemainsCompatible() throws Exception {
        SBMLDocument doc = document();
        var plugin = (FBCModelPlugin) doc.getModel().getPlugin("fbc");
        var objective = plugin.getActiveObjectiveInstance();
        objective.getListOfFluxObjectives().clear();

        assertEquals(0, objective.getFluxObjectiveCount());

        var lp = FbaToOptSolvX.fromSBML(doc);
        assertTrue(lp.getObjectiveCoefficients().values().stream()
                .allMatch(coefficient -> coefficient == 0d));

        System.setProperty(OptSolvXConfig.PROP, "commons-math");

        FluxBalanceAnalysis fba = new FluxBalanceAnalysis(doc);
        assertTrue(fba.solve());
        assertEquals(0d, fba.getObjectiveValue(), 1e-6d);
        assertEquals("obj", fba.getActiveObjective());

        double[] fluxes = fba.getValues();
        assertEquals(3, fluxes.length);

        for (double flux : fluxes) {
            assertTrue(Double.isFinite(flux));
        }
    }

    @Test
    void malformedActiveObjectiveIsRejected() throws Exception {
        SBMLDocument doc = document();
        var plugin = (FBCModelPlugin) doc.getModel().getPlugin("fbc");
        var objective = plugin.getActiveObjectiveInstance();
        objective.unsetType();
        assertThrows(IllegalArgumentException.class, () -> FbaToOptSolvX.fromSBML(doc));
        objective.setType(Objective.Type.MAXIMIZE);
        objective.getListOfFluxObjectives().get(0).unsetCoefficient();
        assertThrows(IllegalArgumentException.class, () -> FbaToOptSolvX.fromSBML(doc));
        plugin.setActiveObjective("unknown");
        assertThrows(IllegalArgumentException.class, () -> FbaToOptSolvX.fromSBML(doc));
    }

    @Test
    void propertyOverridesEnvironmentAndEmptyPropertyDefersToIt() throws Exception {
        checkSelection("", "invalid-environment", "Unknown solver");
        checkSelection("oj", "invalid-environment", "backend=OjAlgoSolver");
        checkSelection("", "cm", "backend=CommonsMathSolver");
    }

    private static void checkSelection(String property, String environment, String expected)
            throws Exception {
        ProcessBuilder builder = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Doptsolvx.solver=" + property, "-cp", System.getProperty("java.class.path"),
                FluxBalanceAnalysisApiTest.class.getName());
        builder.environment().put("OPTSOLVX_SOLVER", environment);
        Process process = builder.redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), output);
        assertTrue(output.contains(expected), output);
    }

    public static void main(String[] args) throws Exception {
        try {
            assertTrue(new FluxBalanceAnalysis(document()).solve());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    private static SBMLDocument document() throws Exception {
        String sbml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <sbml xmlns="http://www.sbml.org/sbml/level3/version1/core"
                      xmlns:fbc="http://www.sbml.org/sbml/level3/version1/fbc/version2"
                      level="3" version="1" fbc:required="false">
                  <model id="testModel" fbc:strict="true">
                    <listOfCompartments>
                      <compartment id="c" size="1" constant="true"/>
                    </listOfCompartments>
                    <listOfSpecies>
                      <species id="S" compartment="c"
                               initialAmount="0"
                               boundaryCondition="false"
                               hasOnlySubstanceUnits="false"
                               constant="false"/>
                    </listOfSpecies>
                    <listOfParameters>
                      <parameter id="lb" value="0" constant="true"/>
                      <parameter id="ub" value="10" constant="true"/>
                    </listOfParameters>
                    <listOfReactions>
                      <reaction id="R_in" reversible="false" fast="false"
                                fbc:lowerFluxBound="lb"
                                fbc:upperFluxBound="ub">
                        <listOfProducts>
                          <speciesReference species="S"
                                            stoichiometry="1"
                                            constant="true"/>
                        </listOfProducts>
                      </reaction>
                      <reaction id="R_out" reversible="false" fast="false"
                                fbc:lowerFluxBound="lb"
                                fbc:upperFluxBound="ub">
                        <listOfReactants>
                          <speciesReference species="S"
                                            stoichiometry="1"
                                            constant="true"/>
                        </listOfReactants>
                      </reaction>
                      <reaction id="R_zero" reversible="false" fast="false"
                                fbc:lowerFluxBound="lb"
                                fbc:upperFluxBound="lb">
                        <listOfProducts>
                          <speciesReference species="S"
                                            stoichiometry="1"
                                            constant="true"/>
                        </listOfProducts>
                      </reaction>
                    </listOfReactions>
                    <fbc:listOfObjectives fbc:activeObjective="obj">
                      <fbc:objective fbc:id="obj" fbc:type="maximize">
                        <fbc:listOfFluxObjectives>
                          <fbc:fluxObjective fbc:reaction="R_out"
                                             fbc:coefficient="1"/>
                        </fbc:listOfFluxObjectives>
                      </fbc:objective>
                    </fbc:listOfObjectives>
                  </model>
                </sbml>
                """;

        return SBMLReader.read(
                new ByteArrayInputStream(
                        sbml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void getValue_rejectsUnknownReactionId() throws Exception {
        FluxBalanceAnalysis fba = new FluxBalanceAnalysis(document());

        assertTrue(fba.solve());

        // Valid reaction with a non-zero flux.
        assertEquals(10.0d, fba.getValue("R_out"), 1e-6d);

        // Valid reaction with a zero flux.
        assertEquals(0.0d, fba.getValue("R_zero"), 1e-6d);

        // Unknown reaction IDs must not return zero.
        assertThrows(NullPointerException.class,
                () -> fba.getValue("unknown_reaction"));
    }
}
