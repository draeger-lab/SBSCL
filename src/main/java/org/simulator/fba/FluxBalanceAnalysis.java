/*
 * ---------------------------------------------------------------------
 * This file is part of Simulation Core Library, a Java-based library
 * for efficient numerical simulation of biological models.
 *
 * Copyright (C) 2007-2022 jointly by the following organizations:
 * 1. University of Tuebingen, Germany
 * 2. Keio University, Japan
 * 3. Harvard University, USA
 * 4. The University of Edinburgh, UK
 * 5. EMBL European Bioinformatics Institute (EBML-EBI), Hinxton, UK
 * 6. The University of California, San Diego, La Jolla, CA, USA
 * 7. The Babraham Institute, Cambridge, UK
 * 8. Duke University, Durham, NC, US
 *
 * This library is free software; you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation. A copy of the license
 * agreement is provided in the file named "LICENSE.txt" included with
 * this software distribution and also available online as
 * <http://www.gnu.org/licenses/lgpl-3.0-standalone.html>.
 * ---------------------------------------------------------------------
 */
package org.simulator.fba;

import static java.text.MessageFormat.format;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

import org.sbml.jsbml.Model;
import org.sbml.jsbml.Reaction;
import org.sbml.jsbml.SBMLDocument;
import org.sbml.jsbml.SBMLException;
import org.sbml.jsbml.ext.fbc.FBCConstants;
import org.sbml.jsbml.ext.fbc.FBCModelPlugin;
import org.sbml.jsbml.ext.fbc.Objective;
import org.sbml.jsbml.validator.ModelOverdeterminedException;

import org.optsolvx.model.AbstractLPModel;
import org.optsolvx.model.Constraint;
import org.optsolvx.model.OptimizationDirection;
import org.optsolvx.model.Variable;
import org.optsolvx.solver.LPSolution;
import org.optsolvx.solver.LPSolverAdapter;
import org.optsolvx.solver.OptSolvXConfig;

import org.simulator.optsolvx.FbaToOptSolvX;

/**
 * Flux Balance Analysis (FBA) for SBML models with FBC version 1 or 2.
 *
 * <p>Translates SBML/FBC models into linear programming problems
 * using {@link FbaToOptSolvX} and solves them through an interchangeable
 * backend selected via {@link OptSolvXConfig}.</p>
 *
 * <p>Equal lower and upper flux bounds are supported directly,
 * without the former SCPSolver-specific epsilon adjustment.</p>
 *
 * @author Andreas Dr&auml;ger
 * @author Ali Ebrahim
 * @author Shalin Shah
 * @author Matthias König
 * @author Michael Gaas
 * @since 1.5
 */
public class FluxBalanceAnalysis {

    private static final transient Logger logger =
            Logger.getLogger(FluxBalanceAnalysis.class.getName());

    /**
     * OptSolvX LP model built from SBML/FBC.
     */
    private final AbstractLPModel lpModel;

    /**
     * Solution returned by the backend.
     */
    private LPSolution lpSolution;

    /**
     * Reactions in stable SBML order.
     */
    private final List<String> reactionsOrdered = new ArrayList<>();

    /**
     * Active FBC objective id (key used in {@link #getSolution()}).
     */
    private final String activeObjective;

    public FluxBalanceAnalysis(SBMLDocument doc)
            throws SBMLException, ModelOverdeterminedException {
        if (doc == null || !doc.isSetModel()) {
            throw new IllegalArgumentException(
                    "Could not find a model definition in the given SBML document.");
        }
        final Model model = doc.getModel();

        // Determine FBC plugin and active objective (kept for API parity).
        final String fbcNSv1 = FBCConstants.getNamespaceURI(doc.getLevel(), doc.getVersion(), 1);
        final String fbcNSv2 = FBCConstants.getNamespaceURI(doc.getLevel(), doc.getVersion(), 2);
        var extension = model.getExtension(FBCConstants.shortLabel);
        final int fbcVersion = extension == null ? 0 : extension.getPackageVersion();

        final FBCModelPlugin mPlug;
        if (fbcVersion == 2) {
            mPlug = (FBCModelPlugin) model.getPlugin(fbcNSv2);
        } else if (fbcVersion == 1) {
            mPlug = (FBCModelPlugin) model.getPlugin(fbcNSv1);
        } else {
            throw new IllegalArgumentException(format(
                    "Cannot conduct flux balance analysis without FBC package in model ''{0}''.",
                    model.getId()));
        }

        final Objective objective = mPlug.getActiveObjectiveInstance();
        if (objective == null) {
            throw new IllegalArgumentException(format(
                    "Cannot conduct FBA without defined objective function in model ''{0}''.",
                    model.getId()));
        }
        this.activeObjective = objective.getId();

        // Preserve reaction order for API methods.
        for (int i = 0; i < model.getReactionCount(); i++) {
            Reaction r = model.getReaction(i);
            reactionsOrdered.add(r.getId());
        }

        // SBML/FBC -> OptSolvX LP model (bridge keeps all biological semantics out of this class).
        this.lpModel = FbaToOptSolvX.fromSBML(doc);
        logger.info(format(
                "FBA: built OptSolvX model (vars={0}, cons={1})",
                lpModel.getVariables().size(), lpModel.getConstraints().size()));
    }

    /**
     * Solve the built LP via OptSolvX.
     * <p>Selection order is the JVM property {@code optsolvx.solver}, the environment
     * variable {@code OPTSOLVX_SOLVER}, model preference, then the global OptSolvX
     * setting (default Commons Math). Unknown names are rejected.</p>
     *
     * Each call invalidates the previous result, including when a backend throws.
     *
     * @return true for a feasible result with a finite objective and all reaction fluxes.
     * @throws IllegalArgumentException if the configured solver name is unknown
     * @throws IllegalStateException if an optional backend cannot be loaded
     */
    public boolean solve() throws NullPointerException {
        lpSolution = null;
        String requested = System.getProperty(OptSolvXConfig.PROP);
        if (requested == null || requested.isEmpty()) {
            requested = System.getenv(OptSolvXConfig.ENV);
        }
        if (requested == null || requested.isEmpty()) {
            requested = lpModel.getPreferredSolver();
        }
        if (requested == null || requested.isEmpty()) {
            // Validate global names too, bypassing the resolver's implicit fallback.
            requested = OptSolvXConfig.getGlobalSolver();
        }
        final LPSolverAdapter backend = OptSolvXConfig.resolve(lpModel, requested);
        logger.info(format(
                "FBA: resolved OptSolvX backend={0} (requested={1})",
                backend.getClass().getSimpleName(), requested));
        LPSolution result = backend.solve(lpModel);
        if (result == null || !result.isFeasible() || !Double.isFinite(result.getObjectiveValue())
                || result.getVariableValues() == null) {
            return false;
        }

        // Publish a snapshot only after every reaction has a finite flux.
        Map<String, Double> fluxes = new LinkedHashMap<>();
        for (String id : reactionsOrdered) {
            Double value = result.getVariableValues().get(id);
            if (value == null || !Double.isFinite(value)) {
                logger.warning(format("FBA: missing or non-finite flux for reaction {0}", id));
                return false;
            }
            fluxes.put(id, value);
        }
        lpSolution = new LPSolution(fluxes, result.getObjectiveValue(), true);
        return true;
    }

    /**
     * Objective value of the current solution.
     */
    public double getObjectiveValue() throws NullPointerException {
        if (lpSolution == null) {
            throw new NullPointerException("No solution available; call solve() first.");
        }
        return lpSolution.getObjectiveValue();
    }

    /**
     * Flux value for a given reaction id.
     */
    public double getValue(String reactionId)
            throws NullPointerException, ArrayIndexOutOfBoundsException {
        if (lpSolution == null) {
            throw new NullPointerException("No solution available; call solve() first.");
        }
        final Double v = lpSolution.getVariableValues().get(reactionId);
        if (v == null) {
            throw new NullPointerException(
                    "No flux value available for reaction: " + reactionId);
        }
        return v.doubleValue();
    }

    /**
     * All flux values in SBML order (array shape preserved from original API).
     */
    public double[] getValues() throws NullPointerException {
        if (lpSolution == null) {
            throw new NullPointerException("No solution available; call solve() first.");
        }
        final double[] vals = new double[reactionsOrdered.size()];
        for (int i = 0; i < reactionsOrdered.size(); i++) {
            vals[i] = getValue(reactionsOrdered.get(i));
        }
        return vals;
    }

    /**
     * Map with objective (under activeObjective id) plus all reaction fluxes.
     */
    public Map<String, Double> getSolution() {
        if (lpSolution == null) {
            throw new NullPointerException("No solution available; call solve() first.");
        }
        final Map<String, Double> map = new LinkedHashMap<>();
        map.put(activeObjective, getObjectiveValue());
        map.putAll(lpSolution.getVariableValues());
        return map;
    }

    /**
     * Returns the ID of the active FBC objective.
     *
     * @return the active objective ID
     */
    public String getActiveObjective() {
        return activeObjective;
    }

    /**
     * Converts an OptSolvX LP model into CPLEX LP format.
     */
    public static class CPLEXConverter {

        public static StringBuffer convertToCPLEX(AbstractLPModel lp) {
            if (lp == null) {
                throw new IllegalArgumentException("Model must not be null.");
            }

            if (!lp.isBuilt()) {
                throw new IllegalStateException("Model must be built before conversion.");
            }

            List<Variable> variables = lp.getVariables();

            if (variables.isEmpty()) {
                throw new IllegalArgumentException("Model must contain variables.");
            }

            StringBuffer cplex = new StringBuffer();

            // Objective
            cplex.append(lp.getDirection() == OptimizationDirection.MAXIMIZE
                    ? "Maximize\n"
                    : "Minimize\n");

            cplex.append(" obj: ");
            appendExpression(cplex, lp, lp.getObjectiveCoefficients());
            cplex.append("\n");

            // Constraints
            cplex.append("Subject To\n");

            List<Constraint> constraints = lp.getConstraints();

            for (int i = 0; i < constraints.size(); i++) {
                Constraint constraint = constraints.get(i);

                cplex.append(" c").append(i).append(": ");
                appendExpression(cplex, lp, constraint.getCoefficients());

                switch (constraint.getRelation()) {
                    case EQ:
                        cplex.append(" = ");
                        break;
                    case GEQ:
                        cplex.append(" >= ");
                        break;
                    case LEQ:
                        cplex.append(" <= ");
                        break;
                    default:
                        throw new IllegalArgumentException(
                                "Unsupported constraint relation: "
                                        + constraint.getRelation());
                }

                cplex.append(constraint.getRhs()).append("\n");
            }

            // Variable bounds
            cplex.append("Bounds\n");

            for (int i = 0; i < variables.size(); i++) {
                Variable variable = variables.get(i);

                double lower = variable.getLowerBound();
                double upper = variable.getUpperBound();

                if (lower == Double.NEGATIVE_INFINITY
                        && upper == Double.POSITIVE_INFINITY) {
                    cplex.append(" x").append(i).append(" free\n");
                } else {
                    cplex.append(" ")
                            .append(formatBound(lower))
                            .append(" <= x").append(i)
                            .append(" <= ")
                            .append(formatBound(upper))
                            .append("\n");
                }
            }

            cplex.append("End\n");

            return cplex;
        }

        /**
         * Appends a linear expression in model variable order.
         */
        private static void appendExpression(
                StringBuffer output,
                AbstractLPModel lp,
                Map<String, Double> coefficients) {

            Map<Integer, Double> terms = new TreeMap<>();

            for (Map.Entry<String, Double> entry : coefficients.entrySet()) {
                double coefficient = entry.getValue();

                if (!Double.isFinite(coefficient)) {
                    throw new IllegalArgumentException(
                            "Non-finite coefficient for " + entry.getKey());
                }

                if (coefficient != 0.0d) {
                    terms.put(lp.getVariableIndex(entry.getKey()), coefficient);
                }
            }

            int termCount = 0;

            for (Map.Entry<Integer, Double> entry : terms.entrySet()) {
                double coefficient = entry.getValue();

                // Wrap long expressions.
                if (termCount > 0 && termCount % 8 == 0) {
                    output.append("\n  ");
                }

                if (termCount == 0) {
                    if (coefficient < 0.0d) {
                        output.append("- ");
                    }
                } else {
                    output.append(coefficient < 0.0d ? " - " : " + ");
                }

                output.append(Math.abs(coefficient))
                        .append(" x")
                        .append(entry.getKey());

                termCount++;
            }

            if (termCount == 0) {
                output.append("0.0 x0");
            }
        }

        /**
         * Formats finite and infinite variable bounds.
         */
        private static String formatBound(double bound) {
            if (bound == Double.NEGATIVE_INFINITY) {
                return "-infinity";
            }

            if (bound == Double.POSITIVE_INFINITY) {
                return "+infinity";
            }

            return Double.toString(bound);
        }
    }
}
