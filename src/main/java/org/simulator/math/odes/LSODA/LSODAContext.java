package org.simulator.math.odes.LSODA;

import java.util.Objects;
import org.apache.commons.math.ode.FirstOrderDifferentialEquations;

public class LSODAContext {

    private FirstOrderDifferentialEquations odeSystem;
    private Object data;
    private int state;
    private int neq;
    private String error;
    private LSODAOptions opt;
    public Object nslast;
    private LSODACommon common;
    private boolean[] constantComponents;

    public LSODAContext() {
    
    }

    public LSODAContext(LSODACommon common, LSODAOptions opt) {
        this.common = common;
        this.opt = opt;
    }

    public LSODAContext(LSODACommon common, LSODAOptions opt, FirstOrderDifferentialEquations odeSystem) {
        this.common = common;
        this.opt = opt;
        this.odeSystem = odeSystem;
    }

    public LSODAContext(LSODAOptions opt, FirstOrderDifferentialEquations odeSystem) {
        this.opt = opt;
        this.odeSystem = odeSystem;
    }

    public LSODAContext(LSODAContext ctx, LSODACommon common) {
        this.state = ctx.state;
        this.neq = ctx.neq;
        this.opt = ctx.opt;
        this.common = common;
        this.constantComponents = ctx.constantComponents;
    }

    public int getNeq() {
        return neq;
    }

    public void setNeq(int neq) {
        this.neq = neq;
    }

    public int getState() {
        return state;
    }

    public void setState(int state) {
        this.state = state;
    }

    public LSODAOptions getOpt() {
        return opt;
    }

    public void setOpt(LSODAOptions opt) {
        this.opt = opt;
    }

    public LSODACommon getCommon() {
        return common;
    }

    public void setCommon(LSODACommon common) {
        this.common = common;
    }

    public FirstOrderDifferentialEquations getOdeSystem() {
        return odeSystem;
    }
    
    public void setOdeSystem(FirstOrderDifferentialEquations odeSystem) {
        this.odeSystem= odeSystem;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    @Override
    public String toString() {
        return "LSODAContext [state=" + state + ", neq=" + neq + ", opt=" + opt + "]";
    }

    @Override
    public int hashCode() {
        int hash = 7;
        hash = 71 * hash + this.state;
        hash = 71 * hash + this.neq;
        hash = 71 * hash + Objects.hashCode(this.opt);
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final LSODAContext other = (LSODAContext) obj;
        if (this.state != other.state) {
            return false;
        }
        if (this.neq != other.neq) {
            return false;
        }
        return Objects.equals(this.opt, other.opt);
    }

    @Override
    protected LSODAContext clone() throws CloneNotSupportedException {
        return new LSODAContext(this, this.common);
    }

    public Object getNslast() {
        return nslast;
    }

    public void setNslast(Object nslast) {
        this.nslast = nslast;
    }

    public boolean[] getConstantComponents() {
        return constantComponents;
    }

    public void setConstantComponents(boolean[] constantComponents) {
        this.constantComponents = constantComponents;
    }
}
