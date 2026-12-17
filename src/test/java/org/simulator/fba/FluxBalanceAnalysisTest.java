package org.simulator.fba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileInputStream;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.optsolvx.solver.OptSolvXConfig;
import org.sbml.jsbml.JSBML;
import org.sbml.jsbml.SBMLDocument;
import org.sbml.jsbml.SBMLReader;
import org.sbml.jsbml.validator.ModelOverdeterminedException;
import org.simulator.TestUtils;

@ResourceLock(Resources.SYSTEM_PROPERTIES)
class FluxBalanceAnalysisTest {

  // COBRApy reference and the original absolute objective tolerance for this fixture.
  private static final double ACTIVE_OBJECTIVE_VALUE = 0.8739215069684307;
  private static final double EPS = 1E-4;

  private final String previous = System.getProperty(OptSolvXConfig.PROP);

  @AfterEach
  void restoreSelection() {
    if (previous == null) {
      System.clearProperty(OptSolvXConfig.PROP);
    } else {
      System.setProperty(OptSolvXConfig.PROP, previous);
    }
  }

  @ParameterizedTest(name = "e_coli_core.xml with {0}")
  @ValueSource(strings = {"commons-math", "ojalgo"})
  void solveEColiCore(String backend) throws Exception {
    String path = TestUtils.getPathForTestResource("/fba/e_coli_core.xml");
    assertObjective(JSBML.readSBML(path), backend);
  }

  @ParameterizedTest(name = "e_coli_core.xml.gz with {0}")
  @ValueSource(strings = {"commons-math", "ojalgo"})
  void solveEColiCoreGZ(String backend) throws Exception {
    String path = TestUtils.getPathForTestResource("/fba/e_coli_core.xml.gz");
    try (FileInputStream input = new FileInputStream(path);
         GZIPInputStream gzip = new GZIPInputStream(input)) {
      assertObjective(SBMLReader.read(gzip), backend);
    }
  }

  private static void assertObjective(SBMLDocument doc, String backend)
      throws ModelOverdeterminedException {
    assertNotNull(doc);
    assertEquals("e_coli_core", doc.getModel().getId());
    System.setProperty(OptSolvXConfig.PROP, backend);
    FluxBalanceAnalysis solver = new FluxBalanceAnalysis(doc);
    assertTrue(solver.solve());
    assertEquals(ACTIVE_OBJECTIVE_VALUE, solver.getObjectiveValue(), EPS);
  }
}
