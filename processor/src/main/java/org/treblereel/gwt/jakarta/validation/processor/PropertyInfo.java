package org.treblereel.gwt.jakarta.validation.processor;

import java.util.List;

public class PropertyInfo {

    private final String name;
    private final String getterName;
    private final String returnType;
    private final List<ConstraintInfo> constraints;

    public PropertyInfo(String name, String getterName,
                        String returnType, List<ConstraintInfo> constraints) {
        this.name = name;
        this.getterName = getterName;
        this.returnType = returnType;
        this.constraints = constraints;
    }

    public String getName() { return name; }
    public String getGetterName() { return getterName; }
    public String getReturnType() { return returnType; }
    public List<ConstraintInfo> getConstraints() { return constraints; }
}
