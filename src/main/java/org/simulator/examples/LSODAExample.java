/*
 * ---------------------------------------------------------------------
 * This file is part of Simulation Core Library, a Java-based library
 * for efficient numerical simulation of biological models.
 *
 * Copyright (C) 2007-2026 jointly by the following organizations:
 * 1. University of Tuebingen, Germany
 * 2. Keio University, Japan
 * 3. Harvard University, USA
 * 4. The University of Edinburgh, UK
 * 5. EMBL European Bioinformatics Institute (EBML-EBI), Hinxton, UK
 * 6. The University of California, San Diego, La Jolla, CA, USA
 * 7. The Babraham Institute, Cambridge, UK
 *
 * This library is free software; you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation. A copy of the license
 * agreement is provided in the file named "LICENSE.txt" included with
 * this software distribution and also available online as
 * <http://www.gnu.org/licenses/lgpl-3.0-standalone.html>.
 * ---------------------------------------------------------------------
 */
package org.simulator.examples;

import java.io.File;
import java.io.IOException;
import javax.xml.stream.XMLStreamException;
import org.apache.commons.math.ode.DerivativeException;
import org.apache.commons.math.ode.FirstOrderDifferentialEquations;
import org.sbml.jsbml.Model;
import org.sbml.jsbml.SBMLException;
import org.sbml.jsbml.SBMLReader;
import org.sbml.jsbml.validator.ModelOverdeterminedException;
import org.simulator.math.odes.LSODA.LSODAIntegrator;
import org.simulator.math.odes.MultiTable;
import org.simulator.sbml.SBMLinterpreter;

/**
 * Runnable command-line example demonstrating {@link LSODAIntegrator} on:
 * <ol>
 *   <li>An SBML model via {@link SBMLinterpreter} (when an SBML file path is provided), and</li>
 *   <li>A direct {@link FirstOrderDifferentialEquations} ODE system (exponential decay).</li>
 * </ol>
 *
 * <p>Usage:
 * <pre>
 *   java -cp <classpath> org.simulator.examples.LSODAExample [sbmlFile] [timeEnd] [stepSize] [relTol] [absTol]
 * </pre>
 */
public class LSODAExample {

    /**
     * Runs the LSODA demonstration.
     *
     * @param args optional: {@code [sbmlFile] [timeEnd] [stepSize] [relTol] [absTol]}
     * @throws XMLStreamException           if the SBML file cannot be parsed
     * @throws IOException                  if the SBML file cannot be read
     * @throws ModelOverdeterminedException if the SBML model is overdetermined
     * @throws SBMLException                if an SBML error occurs
     * @throws DerivativeException          if numerical integration fails
     */
    public static void main(String[] args)
            throws XMLStreamException, IOException, ModelOverdeterminedException, SBMLException,
            DerivativeException {

        runDirectOdeExample();

        if (args.length >= 1) {
            String fileName = args[0];
            double timeEnd = (args.length >= 2) ? Double.parseDouble(args[1]) : 5.0;
            double stepSize = (args.length >= 3) ? Double.parseDouble(args[2]) : 0.5;
            double relTol = (args.length >= 4) ? Double.parseDouble(args[3]) : 1e-6;
            double absTol = (args.length >= 5) ? Double.parseDouble(args[4]) : 1e-10;
            runSbmlExample(new File(fileName), timeEnd, stepSize, relTol, absTol);
        } else {
            System.out.println("\nTip: pass an SBML file path to also run the SBML simulation example:");
            System.out.println(
                    "  org.simulator.examples.LSODAExample src/test/resources/sbml/00001/00001-sbml-l3v1.xml 5.0 0.5");
        }
    }

    /**
     * Simulates an SBML model using {@link SBMLinterpreter} and {@link LSODAIntegrator}.
     */
    public static MultiTable runSbmlExample(
            File sbmlFile, double timeEnd, double stepSize, double relTol, double absTol)
            throws XMLStreamException, IOException, ModelOverdeterminedException, SBMLException,
            DerivativeException {

        Model model = new SBMLReader().readSBML(sbmlFile).getModel();
        SBMLinterpreter interpreter = new SBMLinterpreter(model);

        LSODAIntegrator solver = new LSODAIntegrator(relTol, absTol);
        solver.setStepSize(stepSize);

        int steps = (int) Math.round(timeEnd / stepSize);
        double[] timePoints = new double[steps + 1];
        for (int i = 0; i <= steps; i++) {
            timePoints[i] = Math.min(i * stepSize, timeEnd);
        }

        MultiTable solution = solver.solve(interpreter, interpreter.getInitialValues(), timePoints);
        if (solver.isUnstable()) {
            throw new IllegalStateException("LSODA integration reported instability.");
        }

        System.out.println("\n=== SBML Simulation with LSODAIntegrator ===");
        System.out.printf("Model: %s (%s)%n", model.getId(), sbmlFile.getPath());
        int cols = Math.min(solution.getColumnCount(), 5);
        for (int c = 0; c < cols; c++) {
            System.out.printf("%-14s", solution.getColumnName(c));
        }
        System.out.println();
        for (int r = 0; r < solution.getRowCount(); r++) {
            for (int c = 0; c < cols; c++) {
                System.out.printf("%-14.6g", solution.getValueAt(r, c));
            }
            System.out.println();
        }
        return solution;
    }

    /**
     * Solves {@code dy/dt = -0.5 * y}, {@code y(0) = 1.0} directly with {@link LSODAIntegrator}.
     */
    public static void runDirectOdeExample() throws DerivativeException {
        FirstOrderDifferentialEquations decay = new FirstOrderDifferentialEquations() {
            @Override
            public int getDimension() {
                return 1;
            }

            @Override
            public void computeDerivatives(double t, double[] y, double[] yDot) {
                yDot[0] = -0.5 * y[0];
            }
        };

        LSODAIntegrator solver = new LSODAIntegrator(1e-8, 1e-10);
        solver.prepare(decay, 0, 1, 1);

        double[] y = {1.0};
        double[] t = {0.0};
        double[] targets = {0.5, 1.0, 2.0, 4.0};

        System.out.println("=== Direct ODE Example with LSODAIntegrator (dy/dt = -0.5*y) ===");
        System.out.printf("%-8s %-14s %-14s%n", "t", "LSODA y(t)", "Exact exp(-0.5t)");
        for (double tOut : targets) {
            int flag = solver.lsoda(y, t, tOut);
            if (flag != 2) {
                throw new IllegalStateException("LSODA failed with flag=" + flag + " at t=" + tOut);
            }
            double[] res = solver.getResult();
            System.out.printf("%-8.2f %-14.8f %-14.8f%n", tOut, res[0], Math.exp(-0.5 * tOut));
        }
    }
}