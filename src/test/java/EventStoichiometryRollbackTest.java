import static org.junit.jupiter.api.Assertions.*;

import javax.xml.stream.XMLStreamException;

import org.apache.commons.math.ode.DerivativeException;
import org.junit.jupiter.api.Test;
import org.sbml.jsbml.Model;
import org.sbml.jsbml.SBMLException;
import org.sbml.jsbml.SBMLReader;
import org.sbml.jsbml.validator.ModelOverdeterminedException;
import org.simulator.math.odes.AbstractDESSolver;
import org.simulator.math.odes.AdaptiveStepsizeIntegrator;
import org.simulator.math.odes.LSODA.LSODAIntegrator;
import org.simulator.math.odes.MultiTable;
import org.simulator.math.odes.RosenbrockSolver;
import org.simulator.sbml.SBMLinterpreter;

/**
 * Regression tests for event-assigned {@link org.sbml.jsbml.SpeciesReference} stoichiometries
 * (SBML Test Suite case 00972 and related rollback, delayed-event, and initial-assignment cases).
 */
public class EventStoichiometryRollbackTest {

    private static final double ABS_TOL = 1e-4;
    private static final double REL_TOL = 1e-4;

    // Exact SBML Test Suite semantic case 00972 (L3v1)
    private static final String CASE_00972_L3V1 =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<sbml xmlns=\"http://www.sbml.org/sbml/level3/version1/core\" level=\"3\" version=\"1\">\n"
                    + "  <model id=\"case00972\" name=\"case00972\">\n"
                    + "    <listOfCompartments>\n"
                    + "      <compartment id=\"default_compartment\" spatialDimensions=\"3\" size=\"1\" constant=\"true\"/>\n"
                    + "    </listOfCompartments>\n"
                    + "    <listOfSpecies>\n"
                    + "      <species id=\"X\" compartment=\"default_compartment\" initialConcentration=\"0\""
                    + " hasOnlySubstanceUnits=\"false\" boundaryCondition=\"false\" constant=\"false\"/>\n"
                    + "    </listOfSpecies>\n"
                    + "    <listOfParameters>\n"
                    + "      <parameter id=\"k1\" value=\"1\" constant=\"true\"/>\n"
                    + "    </listOfParameters>\n"
                    + "    <listOfReactions>\n"
                    + "      <reaction id=\"J0\" reversible=\"true\" fast=\"false\">\n"
                    + "        <listOfProducts>\n"
                    + "          <speciesReference id=\"Xref\" species=\"X\" stoichiometry=\"1\" constant=\"false\"/>\n"
                    + "        </listOfProducts>\n"
                    + "        <kineticLaw>\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><ci>k1</ci></math>\n"
                    + "        </kineticLaw>\n"
                    + "      </reaction>\n"
                    + "    </listOfReactions>\n"
                    + "    <listOfEvents>\n"
                    + "      <event id=\"_E0\" useValuesFromTriggerTime=\"true\">\n"
                    + "        <trigger initialValue=\"true\" persistent=\"true\">\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\">\n"
                    + "            <apply><geq/><ci>X</ci><cn type=\"integer\">5</cn></apply>\n"
                    + "          </math>\n"
                    + "        </trigger>\n"
                    + "        <listOfEventAssignments>\n"
                    + "          <eventAssignment variable=\"Xref\">\n"
                    + "            <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><cn type=\"integer\">3</cn></math>\n"
                    + "          </eventAssignment>\n"
                    + "        </listOfEventAssignments>\n"
                    + "      </event>\n"
                    + "    </listOfEvents>\n"
                    + "  </model>\n"
                    + "</sbml>\n";

    private static final String CASE_00972_L3V2 =
            CASE_00972_L3V1
                    .replace(
                            "http://www.sbml.org/sbml/level3/version1/core\" level=\"3\" version=\"1\"",
                            "http://www.sbml.org/sbml/level3/version2/core\" level=\"3\" version=\"2\"")
                    .replace(" fast=\"false\"", "");

    // Delayed event: triggers at X >= 2 (t = 2) with delay = 2 (executes at t = 4), setting Xref = 3.
    // Analytical solution: X(t) = t for t <= 4; X(t) = 4 + 3*(t - 4) for t > 4.
    private static final String DELAYED_STOICHIOMETRY_EVENT_L3V1 =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<sbml xmlns=\"http://www.sbml.org/sbml/level3/version1/core\" level=\"3\" version=\"1\">\n"
                    + "  <model id=\"delayedStoich\">\n"
                    + "    <listOfCompartments>\n"
                    + "      <compartment id=\"c\" spatialDimensions=\"3\" size=\"1\" constant=\"true\"/>\n"
                    + "    </listOfCompartments>\n"
                    + "    <listOfSpecies>\n"
                    + "      <species id=\"X\" compartment=\"c\" initialConcentration=\"0\""
                    + " hasOnlySubstanceUnits=\"false\" boundaryCondition=\"false\" constant=\"false\"/>\n"
                    + "    </listOfSpecies>\n"
                    + "    <listOfParameters>\n"
                    + "      <parameter id=\"k1\" value=\"1\" constant=\"true\"/>\n"
                    + "    </listOfParameters>\n"
                    + "    <listOfReactions>\n"
                    + "      <reaction id=\"J0\" reversible=\"false\" fast=\"false\">\n"
                    + "        <listOfProducts>\n"
                    + "          <speciesReference id=\"Xref\" species=\"X\" stoichiometry=\"1\" constant=\"false\"/>\n"
                    + "        </listOfProducts>\n"
                    + "        <kineticLaw>\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><ci>k1</ci></math>\n"
                    + "        </kineticLaw>\n"
                    + "      </reaction>\n"
                    + "    </listOfReactions>\n"
                    + "    <listOfEvents>\n"
                    + "      <event id=\"E_delay\" useValuesFromTriggerTime=\"true\">\n"
                    + "        <trigger initialValue=\"true\" persistent=\"true\">\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\">\n"
                    + "            <apply><geq/><ci>X</ci><cn type=\"integer\">2</cn></apply>\n"
                    + "          </math>\n"
                    + "        </trigger>\n"
                    + "        <delay>\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><cn type=\"integer\">2</cn></math>\n"
                    + "        </delay>\n"
                    + "        <listOfEventAssignments>\n"
                    + "          <eventAssignment variable=\"Xref\">\n"
                    + "            <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><cn type=\"integer\">3</cn></math>\n"
                    + "          </eventAssignment>\n"
                    + "        </listOfEventAssignments>\n"
                    + "      </event>\n"
                    + "    </listOfEvents>\n"
                    + "  </model>\n"
                    + "</sbml>\n";

    // Two sequential events (useValuesFromTriggerTime="false") targeting the same SpeciesReference:
    // E1 fires at X >= 2 (t = 2), sets Xref = 2; E2 fires at X >= 6 (t = 4), sets Xref = 4.
    private static final String MULTI_EVENT_EVAL_AT_EXEC_L3V1 =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<sbml xmlns=\"http://www.sbml.org/sbml/level3/version1/core\" level=\"3\" version=\"1\">\n"
                    + "  <model id=\"multiStoichEvent\">\n"
                    + "    <listOfCompartments>\n"
                    + "      <compartment id=\"c\" spatialDimensions=\"3\" size=\"1\" constant=\"true\"/>\n"
                    + "    </listOfCompartments>\n"
                    + "    <listOfSpecies>\n"
                    + "      <species id=\"X\" compartment=\"c\" initialConcentration=\"0\""
                    + " hasOnlySubstanceUnits=\"false\" boundaryCondition=\"false\" constant=\"false\"/>\n"
                    + "    </listOfSpecies>\n"
                    + "    <listOfParameters>\n"
                    + "      <parameter id=\"k1\" value=\"1\" constant=\"true\"/>\n"
                    + "    </listOfParameters>\n"
                    + "    <listOfReactions>\n"
                    + "      <reaction id=\"J0\" reversible=\"false\" fast=\"false\">\n"
                    + "        <listOfProducts>\n"
                    + "          <speciesReference id=\"Xref\" species=\"X\" stoichiometry=\"1\" constant=\"false\"/>\n"
                    + "        </listOfProducts>\n"
                    + "        <kineticLaw>\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><ci>k1</ci></math>\n"
                    + "        </kineticLaw>\n"
                    + "      </reaction>\n"
                    + "    </listOfReactions>\n"
                    + "    <listOfEvents>\n"
                    + "      <event id=\"E1\" useValuesFromTriggerTime=\"false\">\n"
                    + "        <trigger initialValue=\"true\" persistent=\"true\">\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\">\n"
                    + "            <apply><geq/><ci>X</ci><cn type=\"integer\">2</cn></apply>\n"
                    + "          </math>\n"
                    + "        </trigger>\n"
                    + "        <listOfEventAssignments>\n"
                    + "          <eventAssignment variable=\"Xref\">\n"
                    + "            <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><cn type=\"integer\">2</cn></math>\n"
                    + "          </eventAssignment>\n"
                    + "        </listOfEventAssignments>\n"
                    + "      </event>\n"
                    + "      <event id=\"E2\" useValuesFromTriggerTime=\"false\">\n"
                    + "        <trigger initialValue=\"true\" persistent=\"true\">\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\">\n"
                    + "            <apply><geq/><ci>X</ci><cn type=\"integer\">6</cn></apply>\n"
                    + "          </math>\n"
                    + "        </trigger>\n"
                    + "        <listOfEventAssignments>\n"
                    + "          <eventAssignment variable=\"Xref\">\n"
                    + "            <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><cn type=\"integer\">4</cn></math>\n"
                    + "          </eventAssignment>\n"
                    + "        </listOfEventAssignments>\n"
                    + "      </event>\n"
                    + "    </listOfEvents>\n"
                    + "  </model>\n"
                    + "</sbml>\n";

    // L3 SpeciesReference with stoichiometry omitted, set by InitialAssignment to 2, then by Event to 5 at X >= 4 (t = 2).
    // Analytical solution: X(t) = 2*t for t <= 2; X(t) = 4 + 5*(t - 2) for t > 2.
    private static final String INITIAL_ASSIGNMENT_PLUS_EVENT_L3V1 =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                    + "<sbml xmlns=\"http://www.sbml.org/sbml/level3/version1/core\" level=\"3\" version=\"1\">\n"
                    + "  <model id=\"initAssignAndEventStoich\">\n"
                    + "    <listOfCompartments>\n"
                    + "      <compartment id=\"c\" spatialDimensions=\"3\" size=\"1\" constant=\"true\"/>\n"
                    + "    </listOfCompartments>\n"
                    + "    <listOfSpecies>\n"
                    + "      <species id=\"X\" compartment=\"c\" initialConcentration=\"0\""
                    + " hasOnlySubstanceUnits=\"false\" boundaryCondition=\"false\" constant=\"false\"/>\n"
                    + "    </listOfSpecies>\n"
                    + "    <listOfParameters>\n"
                    + "      <parameter id=\"k1\" value=\"1\" constant=\"true\"/>\n"
                    + "    </listOfParameters>\n"
                    + "    <listOfInitialAssignments>\n"
                    + "      <initialAssignment symbol=\"Xref\">\n"
                    + "        <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><cn type=\"integer\">2</cn></math>\n"
                    + "      </initialAssignment>\n"
                    + "    </listOfInitialAssignments>\n"
                    + "    <listOfReactions>\n"
                    + "      <reaction id=\"J0\" reversible=\"false\" fast=\"false\">\n"
                    + "        <listOfProducts>\n"
                    + "          <speciesReference id=\"Xref\" species=\"X\" constant=\"false\"/>\n"
                    + "        </listOfProducts>\n"
                    + "        <kineticLaw>\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><ci>k1</ci></math>\n"
                    + "        </kineticLaw>\n"
                    + "      </reaction>\n"
                    + "    </listOfReactions>\n"
                    + "    <listOfEvents>\n"
                    + "      <event id=\"E_init\" useValuesFromTriggerTime=\"true\">\n"
                    + "        <trigger initialValue=\"true\" persistent=\"true\">\n"
                    + "          <math xmlns=\"http://www.w3.org/1998/Math/MathML\">\n"
                    + "            <apply><geq/><ci>X</ci><cn type=\"integer\">4</cn></apply>\n"
                    + "          </math>\n"
                    + "        </trigger>\n"
                    + "        <listOfEventAssignments>\n"
                    + "          <eventAssignment variable=\"Xref\">\n"
                    + "            <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><cn type=\"integer\">5</cn></math>\n"
                    + "          </eventAssignment>\n"
                    + "        </listOfEventAssignments>\n"
                    + "      </event>\n"
                    + "    </listOfEvents>\n"
                    + "  </model>\n"
                    + "</sbml>\n";

    private static double[] linspace(double start, double end, int steps) {
        double[] t = new double[steps + 1];
        double dt = (end - start) / steps;
        for (int i = 0; i <= steps; i++) {
            t[i] = start + i * dt;
        }
        return t;
    }

    private static MultiTable simulate(String sbmlXml, AbstractDESSolver solver, double[] timePoints)
            throws XMLStreamException, ModelOverdeterminedException, SBMLException, DerivativeException {
        Model model = (new SBMLReader()).readSBMLFromString(sbmlXml).getModel();
        assertNotNull(model);
        if (solver instanceof AdaptiveStepsizeIntegrator) {
            ((AdaptiveStepsizeIntegrator) solver).setAbsTol(ABS_TOL);
            ((AdaptiveStepsizeIntegrator) solver).setRelTol(REL_TOL);
        }
        solver.setStepSize(timePoints[1] - timePoints[0]);
        SBMLinterpreter interpreter = new SBMLinterpreter(model);
        MultiTable result = solver.solve(interpreter, interpreter.getInitialValues(), timePoints);
        assertNotNull(result, solver.getName() + " returned null");
        assertFalse(solver.isUnstable(), solver.getName() + " reported unstable integration");
        return result;
    }

    private static void assertCase00972(String sbmlXml, AbstractDESSolver solver)
            throws XMLStreamException, ModelOverdeterminedException, SBMLException, DerivativeException {
        double[] timePoints = linspace(0.0, 10.0, 100);
        MultiTable actual = simulate(sbmlXml, solver, timePoints);
        MultiTable.Block.Column xCol = actual.getColumn("X");
        MultiTable.Block.Column xrefCol = actual.getColumn("Xref");
        assertNotNull(xCol, solver.getName() + " missing X column");
        assertNotNull(xrefCol, solver.getName() + " missing Xref column");

        for (int i = 0; i < timePoints.length; i++) {
            double t = timePoints[i];
            double expectedX = (t <= 5.0) ? t : 5.0 + 3.0 * (t - 5.0);
            double tol = ABS_TOL + REL_TOL * Math.abs(expectedX);
            assertEquals(expectedX, xCol.getValue(i), tol,
                    solver.getName() + " X mismatch at t=" + t);
            if (t < 4.95) {
                assertEquals(1.0, xrefCol.getValue(i), 1e-12,
                        solver.getName() + " Xref should stay 1 before trigger at t=" + t);
            } else if (t > 5.05) {
                assertEquals(3.0, xrefCol.getValue(i), 1e-12,
                        solver.getName() + " Xref should be 3 after trigger at t=" + t);
            }
        }
    }

    @Test
    void case00972L3v1WithLSODA() throws Exception {
        assertCase00972(CASE_00972_L3V1, new LSODAIntegrator());
    }

    @Test
    void case00972L3v2WithLSODA() throws Exception {
        assertCase00972(CASE_00972_L3V2, new LSODAIntegrator());
    }

    @Test
    void case00972L3v1WithRosenbrock() throws Exception {
        assertCase00972(CASE_00972_L3V1, new RosenbrockSolver());
    }

    @Test
    void delayedEventDoesNotMutateStoichiometryAtTriggerTime() throws Exception {
        double[] timePoints = linspace(0.0, 6.0, 60);
        for (AbstractDESSolver solver : new AbstractDESSolver[] {
                new LSODAIntegrator(), new RosenbrockSolver() }) {
            MultiTable actual = simulate(DELAYED_STOICHIOMETRY_EVENT_L3V1, solver, timePoints);
            MultiTable.Block.Column xCol = actual.getColumn("X");
            assertNotNull(xCol);
            for (int i = 0; i < timePoints.length; i++) {
                double t = timePoints[i];
                double expected = (t <= 4.0) ? t : 4.0 + 3.0 * (t - 4.0);
                double tol = ABS_TOL + REL_TOL * Math.abs(expected);
                assertEquals(expected, xCol.getValue(i), tol,
                        solver.getName() + " delayed stoichiometry X mismatch at t=" + t);
            }
        }
    }

    @Test
    void multipleEventsWithUseValuesFromTriggerTimeFalse() throws Exception {
        double[] timePoints = linspace(0.0, 6.0, 60);
        for (AbstractDESSolver solver : new AbstractDESSolver[] {
                new LSODAIntegrator(), new RosenbrockSolver() }) {
            MultiTable actual = simulate(MULTI_EVENT_EVAL_AT_EXEC_L3V1, solver, timePoints);
            MultiTable.Block.Column xCol = actual.getColumn("X");
            assertNotNull(xCol);
            for (int i = 0; i < timePoints.length; i++) {
                double t = timePoints[i];
                double expected;
                if (t <= 2.0) {
                    expected = t;
                } else if (t <= 4.0) {
                    expected = 2.0 + 2.0 * (t - 2.0);
                } else {
                    expected = 6.0 + 4.0 * (t - 4.0);
                }
                double tol = ABS_TOL + REL_TOL * Math.abs(expected);
                assertEquals(expected, xCol.getValue(i), tol,
                        solver.getName() + " multi-event stoichiometry X mismatch at t=" + t);
            }
        }
    }

    @Test
    void initialAssignmentAndEventOnUnsetStoichiometry() throws Exception {
        double[] timePoints = linspace(0.0, 4.0, 40);
        for (AbstractDESSolver solver : new AbstractDESSolver[] {
                new LSODAIntegrator(), new RosenbrockSolver() }) {
            MultiTable actual = simulate(INITIAL_ASSIGNMENT_PLUS_EVENT_L3V1, solver, timePoints);
            MultiTable.Block.Column xCol = actual.getColumn("X");
            assertNotNull(xCol);
            for (int i = 0; i < timePoints.length; i++) {
                double t = timePoints[i];
                double expected = (t <= 2.0) ? 2.0 * t : 4.0 + 5.0 * (t - 2.0);
                double tol = ABS_TOL + REL_TOL * Math.abs(expected);
                assertEquals(expected, xCol.getValue(i), tol,
                        solver.getName() + " initialAssignment + event stoichiometry X mismatch at t=" + t);
            }
        }
    }
}