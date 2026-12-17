package org.simulator.optsolvx;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.optsolvx.model.AbstractLPModel;
import org.optsolvx.model.Constraint;
import org.sbml.jsbml.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

public class SparseMassBalanceTests {

    private static final double EPS = 1e-9d;

    @Test
    public void repeatedReactantsAndProductsAreAccumulated()
            throws Exception {

        SBMLDocument doc = createDocument();
        Model model = doc.getModel();

        Reaction reaction = model.createReaction("R1");
        reaction.setReversible(false);
        reaction.setFast(false);

        addReactant(reaction, 2.0d);
        addReactant(reaction, 3.0d);

        addProduct(reaction, 1.0d);
        addProduct(reaction, 1.5d);

        AbstractLPModel lp = FbaToOptSolvX.fromSBML(doc);

        Constraint constraint = lp.getConstraint("mb_A");

        assertEquals(1, lp.getConstraints().size());
        assertEquals(1, constraint.getCoefficients().size());
        assertEquals(-2.5d,
                constraint.getCoefficients().get("R1"), EPS);
        assertEquals(Constraint.Relation.EQ,
                constraint.getRelation());
        assertEquals(0.0d, constraint.getRhs(), EPS);
    }

    @Test
    public void zeroCoefficientIsRemovedFromNonEmptyConstraint()
            throws Exception {

        SBMLDocument doc = createDocument();
        Model model = doc.getModel();

        Reaction cancelling = model.createReaction("R1");
        cancelling.setReversible(false);
        cancelling.setFast(false);

        addReactant(cancelling, 2.0d);
        addProduct(cancelling, 2.0d);

        Reaction remaining = model.createReaction("R2");
        remaining.setReversible(false);
        remaining.setFast(false);

        addProduct(remaining, 3.0d);

        AbstractLPModel lp = FbaToOptSolvX.fromSBML(doc);

        Constraint constraint = lp.getConstraint("mb_A");

        assertEquals(1, lp.getConstraints().size());
        assertEquals(1, constraint.getCoefficients().size());
        assertFalse(constraint.getCoefficients().containsKey("R1"));

        assertEquals(3.0d,
                constraint.getCoefficients().get("R2"), EPS);
    }

    @Test
    public void initialAssignmentControlsStoichiometry()
            throws Exception {

        String assignment =
                "<listOfInitialAssignments>"
                + "<initialAssignment symbol=\"srA\">"
                + math(3.0d)
                + "</initialAssignment>"
                + "</listOfInitialAssignments>";

        AbstractLPModel lp = buildAssignedModel(
                assignment, true);

        assertEquals(-3.0d,
                lp.getConstraint("mb_A")
                  .getCoefficients().get("R1"), EPS);
    }

    @Test
    public void assignmentRuleControlsStoichiometry()
            throws Exception {

        String assignment =
                "<listOfRules>"
                + "<assignmentRule variable=\"srA\">"
                + math(4.0d)
                + "</assignmentRule>"
                + "</listOfRules>";

        AbstractLPModel lp = buildAssignedModel(
                assignment, false);

        assertEquals(-4.0d,
                lp.getConstraint("mb_A")
                  .getCoefficients().get("R1"), EPS);
    }

    @ParameterizedTest
    @CsvSource({"true,missing", "false,missing", "true,", "false,"})
    void invalidReferencesCannotDisappearFromBalances(boolean reactant, String species) {
        SBMLDocument doc = createDocument();
        Reaction reaction = doc.getModel().createReaction("R_bad");
        reaction.setReversible(false);
        reaction.setFast(false);
        SpeciesReference sr = reactant ? reaction.createReactant() : reaction.createProduct();
        sr.setConstant(true);
        sr.setStoichiometry(1d);
        if (species != null) {
            sr.setSpecies(species);
        }
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> FbaToOptSolvX.fromSBML(doc));
        assertTrue(error.getMessage().contains("R_bad"));
    }

    private static SBMLDocument createDocument() {

        SBMLDocument doc = new SBMLDocument(3, 1);
        Model model = doc.createModel("m");

        Compartment compartment =
                model.createCompartment("c");

        compartment.setConstant(true);
        compartment.setSize(1.0d);
        compartment.setSpatialDimensions(3);

        Species species = model.createSpecies("A");

        species.setCompartment("c");
        species.setBoundaryCondition(false);
        species.setConstant(false);
        species.setHasOnlySubstanceUnits(true);
        species.setInitialAmount(0.0d);

        return doc;
    }

    private static void addReactant(
            Reaction reaction, double coefficient) {

        SpeciesReference reference = reaction.createReactant();
        reference.setSpecies("A");
        reference.setStoichiometry(coefficient);
        reference.setConstant(true);
    }

    private static void addProduct(
            Reaction reaction, double coefficient) {

        SpeciesReference reference = reaction.createProduct();
        reference.setSpecies("A");
        reference.setStoichiometry(coefficient);
        reference.setConstant(true);
    }

    private static String math(double value) {
        return "<math xmlns=\"http://www.w3.org/1998/Math/MathML\">"
                + "<cn>" + value + "</cn></math>";
    }

    private static AbstractLPModel buildAssignedModel(
            String assignment, boolean constant)
            throws Exception {

        String xml =
                "<sbml xmlns=\"http://www.sbml.org/sbml/level3/version1/core\""
                + " level=\"3\" version=\"1\">"
                + "<model id=\"m\">"
                + "<listOfCompartments>"
                + "<compartment id=\"c\" size=\"1\""
                + " spatialDimensions=\"3\" constant=\"true\"/>"
                + "</listOfCompartments>"
                + "<listOfSpecies>"
                + "<species id=\"A\" compartment=\"c\""
                + " initialAmount=\"0\" boundaryCondition=\"false\""
                + " hasOnlySubstanceUnits=\"true\" constant=\"false\"/>"
                + "</listOfSpecies>"
                + assignment
                + "<listOfReactions>"
                + "<reaction id=\"R1\" reversible=\"false\" fast=\"false\">"
                + "<listOfReactants>"
                + "<speciesReference id=\"srA\" species=\"A\""
                + " stoichiometry=\"1\" constant=\"" + constant + "\"/>"
                + "</listOfReactants>"
                + "</reaction>"
                + "</listOfReactions>"
                + "</model></sbml>";

        try (ByteArrayInputStream input =
                     new ByteArrayInputStream(
                             xml.getBytes(StandardCharsets.UTF_8))) {

            return FbaToOptSolvX.fromSBML(
                    SBMLReader.read(input));
        }
    }
}
