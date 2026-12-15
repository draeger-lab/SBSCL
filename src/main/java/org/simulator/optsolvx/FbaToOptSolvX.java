package org.simulator.optsolvx;

import org.optsolvx.model.AbstractLPModel;
import org.optsolvx.model.Constraint;
import org.optsolvx.model.OptimizationDirection;
import org.sbml.jsbml.*;
import org.sbml.jsbml.ext.fbc.*;
import org.simulator.sbml.SBMLinterpreter;

import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Translates SBML/FBC models into solver-independent LP models.
 * Maps reactions to variables, builds mass-balance constraints,
 * and sets the active objective.
 * Uses SBMLinterpreter to evaluate initial assignments and assignment rules.
 *
 * StoichiometryMath is not supported because FBC requires SBML Level 3.
 */
public final class FbaToOptSolvX {
    private static final Logger LOGGER = Logger.getLogger(FbaToOptSolvX.class.getName());

    private FbaToOptSolvX() { /* no instances */ }

    /** Build an OptSolvX LP model from SBML/FBC (v1 or v2). */
    public static AbstractLPModel fromSBML(SBMLDocument doc) {
        if (doc == null || !doc.isSetModel()) {
            throw new IllegalArgumentException("SBMLDocument must contain a Model.");
        }
        final Model m = doc.getModel();

        // Evaluate SBML initial assignments and assignment rules.
        final SBMLinterpreter interpreter;

        try {
            interpreter = new SBMLinterpreter(m);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Could not initialize the SBML interpreter.", e);
        }

        // Prepare LP model
        final AbstractLPModel lp = new AbstractLPModel();

        // Cache SBML lists once to avoid repeated getter calls in hot paths
        final List<Reaction> reactions = m.getListOfReactions();   // cached reaction list
        final List<Species>  speciesList = m.getListOfSpecies();   // cached species list

        // Resolve FBC namespaces for level/version
        final int level = doc.getLevel();
        final int version = doc.getVersion();
        final String fbcNSv1 = FBCConstants.getNamespaceURI(level, version, 1);
        final String fbcNSv2 = FBCConstants.getNamespaceURI(level, version, 2);
        // Detect the FBC package version and strictness.
        final FBCModelPlugin mpV1 =
                (FBCModelPlugin) m.getPlugin(fbcNSv1);

        final FBCModelPlugin mpV2 =
                (FBCModelPlugin) m.getPlugin(fbcNSv2);

        final boolean isFbcV1 =
                mpV1 != null && mpV1.getPackageVersion() == 1;

        final boolean isFbcV2 =
                mpV2 != null && mpV2.getPackageVersion() == 2;

        final boolean isStrictFbcV2 =
                isFbcV2
                        && mpV2.isSetStrict()
                        && mpV2.getStrict();

        // --- 1) Variables (reactions) with bounds ---------------------------------------------
        // Initialize default bounds and override them with explicit FBC bounds.
        final Map<String, Double> lb = new LinkedHashMap<String, Double>(Math.max(16, reactions.size() * 2));
        final Map<String, Double> ub = new LinkedHashMap<String, Double>(Math.max(16, reactions.size() * 2));

        for (Reaction r : reactions) {
            String rid = r.getId();
            if (!r.isSetId() || lb.containsKey(rid)) {
                throw new IllegalArgumentException("Missing or duplicate reaction ID: " + rid);
            }
            // Infer missing bounds from reaction reversibility.
            double lower = (isFbcV1 || isFbcV2) && r.getReversible()
                    ? Double.NEGATIVE_INFINITY
                    : 0.0d;

            double upper = Double.POSITIVE_INFINITY;

            // FBC v2: resolve and validate flux bound parameter references.
            FBCReactionPlugin rp = r.isSetPlugin(fbcNSv2)
                    ? (FBCReactionPlugin) r.getPlugin(fbcNSv2)
                    : null;

            // Strict FBC v2 models require both flux bound references.
            if (isStrictFbcV2) {
                if (rp == null || !rp.isSetLowerFluxBound()) {
                    throw new IllegalArgumentException(
                            MessageFormat.format(
                                    "Missing lower flux bound for reaction {0} in strict FBC v2 model.",
                                    rid));
                }

                if (!rp.isSetUpperFluxBound()) {
                    throw new IllegalArgumentException(
                            MessageFormat.format(
                                    "Missing upper flux bound for reaction {0} in strict FBC v2 model.",
                                    rid));
                }
            }

            if (rp != null) {
                if (rp.isSetLowerFluxBound()) {
                    Parameter lpi = rp.getLowerFluxBoundInstance();

                    if (lpi == null) {
                        throw new IllegalArgumentException(
                                MessageFormat.format(
                                        "Unresolved lower flux bound parameter {0} for reaction {1}.",
                                        rp.getLowerFluxBound(), rid));
                    }

                    lower = valueOf(lpi, interpreter);
                }

                if (rp.isSetUpperFluxBound()) {
                    Parameter upi = rp.getUpperFluxBoundInstance();

                    if (upi == null) {
                        throw new IllegalArgumentException(
                                MessageFormat.format(
                                        "Unresolved upper flux bound parameter {0} for reaction {1}.",
                                        rp.getUpperFluxBound(), rid));
                    }

                    upper = valueOf(upi, interpreter);
                }
            }
            // Store preliminary bounds; FBC v1 may override below via FluxBounds list
            lb.put(rid, lower);
            ub.put(rid, upper);
        }

        // FBC v1: combine explicit flux bounds.
        final Map<String, Double> explicitLb = new LinkedHashMap<>();
        final Map<String, Double> explicitUb = new LinkedHashMap<>();

        if (mpV1 != null && mpV1.isSetListOfFluxBounds()) {

            for (FluxBound fb : mpV1.getListOfFluxBounds()) {
                String rid = fb.getReaction();

                // Validate the referenced reaction.
                if (rid == null || !lb.containsKey(rid)) {
                    throw new IllegalArgumentException(
                            "Unknown reaction reference in flux bound: " + rid);
                }

                if (!fb.isSetOperation() || !fb.isSetValue()) {
                    throw new IllegalArgumentException("Incomplete flux bound for reaction " + rid);
                }
                double value = fb.getValue();

                switch (fb.getOperation()) {
                    case GREATER_EQUAL:
                        explicitLb.merge(rid, value, Math::max);
                        break;

                    case LESS_EQUAL:
                        explicitUb.merge(rid, value, Math::min);
                        break;

                    case EQUAL:
                        explicitLb.merge(rid, value, Math::max);
                        explicitUb.merge(rid, value, Math::min);
                        break;

                    default:
                        throw new IllegalArgumentException(
                                "Unsupported flux bound operation for reaction " + rid);
                }
            }

            lb.putAll(explicitLb);
            ub.putAll(explicitUb);
        }

        // Add variables to LP.
        for (Reaction r : reactions) {
            String rid = r.getId();

            double lower = nvl(lb.get(rid), 0.0d);
            double upper = nvl(ub.get(rid), Double.POSITIVE_INFINITY);

            // Reject invalid bounds for real-valued flux variables.
            if (Double.isNaN(lower)
                    || Double.isNaN(upper)
                    || lower == Double.POSITIVE_INFINITY
                    || upper == Double.NEGATIVE_INFINITY
                    || lower > upper) {

                throw new IllegalArgumentException(
                        MessageFormat.format(
                                "Invalid bounds for reaction {0}: [{1}, {2}]",
                                rid, lower, upper));
            }

            lp.addVariable(rid, lower, upper);
        }

        // --- 2) Mass-balance constraints S*v = 0 ----------------------------

        // Store sparse coefficients for non-boundary species.
        final Map<String, Map<String, Double>> speciesCoefficients =
                new LinkedHashMap<>();

        for (Species s : speciesList) {
            if (!s.isSetId()) {
                throw new IllegalArgumentException("Missing species ID.");
            }
            if (!(s.isSetBoundaryCondition() && s.getBoundaryCondition())) {
                speciesCoefficients.put(
                        s.getId(), new LinkedHashMap<>());
            }
        }

        // Traverse each reaction and its participants once.
        for (Reaction r : reactions) {
            final String rid = r.getId();

            for (SpeciesReference sr : r.getListOfReactants()) {
                addTerm(m, speciesCoefficients, rid, sr, -1d, interpreter);
            }
            for (SpeciesReference sr : r.getListOfProducts()) {
                addTerm(m, speciesCoefficients, rid, sr, 1d, interpreter);
            }
        }

        // Preserve species order and omit zero coefficients.
        for (Map.Entry<String, Map<String, Double>> entry
                : speciesCoefficients.entrySet()) {

            Map<String, Double> coeffs = entry.getValue();

            coeffs.entrySet().removeIf(
                    term -> term.getValue() == 0.0d);

            if (!coeffs.isEmpty()) {
                lp.addConstraint(
                        "mb_" + entry.getKey(),
                        coeffs,
                        Constraint.Relation.EQ,
                        0.0d);
            }
        }

        // --- 3) Objective (active FBC objective) -----------------------------------------------
        Map<String, Double> obj = new LinkedHashMap<>();
        OptimizationDirection dir = OptimizationDirection.MAXIMIZE; // sensible default

        // Prefer FBC v2 at model level; fall back to v1.
        FBCModelPlugin mp = (mpV2 != null) ? mpV2 : mpV1;

        if (mp != null && mp.isSetActiveObjective()) {
            Objective o = mp.getActiveObjectiveInstance();
            if (o == null || !o.isSetType()) {
                throw new IllegalArgumentException("Invalid active objective: " + mp.getActiveObjective());
            }

            if (o.getFluxObjectiveCount() == 0) {
                LOGGER.warning("Empty active FBC objective: " + o.getId()
                        + "; using a constant zero objective for compatibility.");
            }
            dir = o.getType() == Objective.Type.MINIMIZE
                    ? OptimizationDirection.MINIMIZE : OptimizationDirection.MAXIMIZE;

            // Coefficients
            for (FluxObjective fo : o.getListOfFluxObjectives()) {
                String rid = fo.getReaction();

                // Validate the referenced reaction.
                if (rid == null || !lb.containsKey(rid)) {
                    throw new IllegalArgumentException(
                            "Unknown reaction reference in objective: " + rid);
                }

                if (!fo.isSetCoefficient()) {
                    throw new IllegalArgumentException("Missing objective coefficient for " + rid);
                }
                double coefficient = fo.getCoefficient();

                // Reject non-finite objective coefficients.
                if (!Double.isFinite(coefficient)) {
                    throw new IllegalArgumentException(
                            "Non-finite objective coefficient for reaction " + rid + ".");
                }

                // Accumulate coefficients and reject numerical overflow.
                double combined = obj.getOrDefault(rid, 0.0d) + coefficient;

                if (!Double.isFinite(combined)) {
                    throw new IllegalArgumentException(
                            "Objective coefficient overflow for reaction " + rid + ".");
                }

                obj.put(rid, combined);
            }
        } else {
            LOGGER.warning("FBC Objective not set; using empty objective (objective=0).");
        }

        if (!obj.isEmpty()) {
            lp.setObjective(obj, dir);
        } else {
            // Keep objective empty → objective value will be 0.0; direction still recorded if needed
            lp.setObjective(new LinkedHashMap<String, Double>(), dir);
        }

        // --- 4) Finalize & Log -----------------------------------------------------------------
        lp.build();
        LOGGER.info(MessageFormat.format(
                "FbaToOptSolvX: built LP (vars={0}, cons={1}, objectiveVars={2}, dir={3})",
                lp.getVariables().size(),
                lp.getConstraints().size(),
                obj.size(),
                dir
        ));
        return lp;
    }

    // --- Helpers -----------------------------------------------------------------------------

    /**
     * Returns the evaluated parameter value.
     */
    private static double valueOf(
            Parameter p, SBMLinterpreter interpreter) {

        if (!p.isSetValue() && p.getModel().getInitialAssignmentBySymbol(p.getId()) == null
                && p.getModel().getAssignmentRuleByVariable(p.getId()) == null) {
            throw new IllegalArgumentException("Undefined flux bound: " + p.getId());
        }

        double value = interpreter.getCurrentValueOf(p.getId());

        if (Double.isNaN(value)) {
            throw new IllegalArgumentException(
                    "Could not evaluate flux bound: " + p.getId());
        }

        return value;
    }

    /** Null-safe value with default. */
    private static double nvl(Double v, double def) {
        return (v != null) ? v.doubleValue() : def;
    }

    private static void addTerm(Model model, Map<String, Map<String, Double>> rows,
            String reaction, SpeciesReference reference, double sign, SBMLinterpreter interpreter) {
        String species = reference.getSpecies();
        if (!reference.isSetSpecies() || !model.containsSpecies(species)) {
            throw new IllegalArgumentException(
                    "Invalid species reference in reaction " + reaction + ": " + species);
        }
        Map<String, Double> row = rows.get(species);
        if (row == null) {
            return; // Resolved boundary species.
        }
        double sum = row.getOrDefault(reaction, 0d) + sign * stoich(reference, interpreter);
        if (!Double.isFinite(sum)) {
            throw new IllegalArgumentException("Stoichiometry overflow in reaction " + reaction);
        }
        row.put(reaction, sum);
    }

    /**
     * Returns the evaluated stoichiometric coefficient.
     */
    private static double stoich(
            SpeciesReference sr, SBMLinterpreter interpreter) {

        double value;

        if (sr.isSetId()) {
            // Respect assignments targeting the species reference.
            value = interpreter.getCurrentStoichiometry(sr.getId());
        } else {
            value = sr.isSetStoichiometry()
                    ? sr.getStoichiometry()
                    : 1.0d;
        }

        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(
                    "Invalid stoichiometry for species: " + sr.getSpecies());
        }

        return value;
    }
}
