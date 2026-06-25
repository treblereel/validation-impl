<#-- processor/src/main/resources/templates/validator.ftl -->
<#if packageName?has_content>
package ${packageName};

</#if>

import java.util.HashSet;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import org.treblereel.gwt.jakarta.validation.ConstraintViolationImpl;

public class ${beanName}Validator {

    public static final ${beanName}Validator INSTANCE = new ${beanName}Validator();

    public Set<ConstraintViolation<${beanName}>> validate(${beanName} bean) {
        Set<ConstraintViolation<${beanName}>> violations = new HashSet<>();
<#list properties as property>
        validate_${property.name}(bean, violations);
</#list>
        return violations;
    }
<#list properties as property>

    private void validate_${property.name}(${beanName} bean, Set<ConstraintViolation<${beanName}>> violations) {
<#list property.constraints as constraint>
        {
            ${constraint.validatorPackage}.${constraint.validatorClassName} validator = new ${constraint.validatorPackage}.${constraint.validatorClassName}();
<#if constraint.hasInitialize>
            validator.initialize(${constraint.initArgsString});
</#if>
            if (!validator.isValid(bean.${property.getterName}())) {
                violations.add(ConstraintViolationImpl.of(
                        "${constraint.messageTemplate}",
                        "${property.name}",
                        bean.${property.getterName}(),
                        bean));
            }
        }
</#list>
    }
</#list>
}
