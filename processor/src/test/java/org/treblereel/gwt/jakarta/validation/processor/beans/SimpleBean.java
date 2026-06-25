package org.treblereel.gwt.jakarta.validation.processor.beans;

import jakarta.validation.constraints.NotNull;
import org.treblereel.gwt.jakarta.validation.Validatable;

@Validatable
public class SimpleBean {
    @NotNull
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
