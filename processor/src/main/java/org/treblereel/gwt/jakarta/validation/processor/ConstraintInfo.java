package org.treblereel.gwt.jakarta.validation.processor;

import java.util.List;

public class ConstraintInfo {

    private final String validatorClassName;
    private final String validatorPackage;
    private final String messageTemplate;
    private final List<String> initArgs;

    public ConstraintInfo(String validatorClassName, String validatorPackage,
                          String messageTemplate, List<String> initArgs) {
        this.validatorClassName = validatorClassName;
        this.validatorPackage = validatorPackage;
        this.messageTemplate = messageTemplate;
        this.initArgs = initArgs;
    }

    public String getValidatorClassName() { return validatorClassName; }
    public String getValidatorPackage() { return validatorPackage; }
    public String getMessageTemplate() { return messageTemplate; }
    public List<String> getInitArgs() { return initArgs; }
    public boolean getHasInitialize() { return !initArgs.isEmpty(); }
    public String getInitArgsString() { return String.join(", ", initArgs); }
}
