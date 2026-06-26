<#-- processor/src/main/resources/templates/validator.ftl -->
<#if packageName?has_content>
package ${packageName};

</#if>

import java.util.HashSet;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import org.treblereel.gwt.jakarta.validation.AbstractValidator;
import org.treblereel.gwt.jakarta.validation.ConstraintViolationImpl;

public class ${beanName}Validator extends AbstractValidator<${beanName}> {

    public static final ${beanName}Validator INSTANCE = new ${beanName}Validator();

    @Override
    protected Set<ConstraintViolation<${beanName}>> doValidate(${beanName} bean, Set<Class<?>> _groups) {
        Set<ConstraintViolation<${beanName}>> violations = new HashSet<>();
<#list properties as property>
        validate_${property.name}(bean, violations, _groups);
</#list>
        return violations;
    }
<#list properties as property>

    private void validate_${property.name}(${beanName} bean, Set<ConstraintViolation<${beanName}>> violations, Set<Class<?>> _groups) {
<#list property.constraints as constraint>
<#if constraint.defaultGroupOnly>
        if (_groups.contains(jakarta.validation.groups.Default.class)) {
<#else>
        if (<#list constraint.groups as g>_groups.contains(${g}.class)<#if g_has_next> || </#if></#list>) {
</#if>
            ${constraint.validatorPackage}.${constraint.validatorClassName} validator = new ${constraint.validatorPackage}.${constraint.validatorClassName}();
<#if constraint.hasInitialize>
            validator.initialize(${constraint.initArgsString});
</#if>
            if (!validator.isValid(bean.${property.getterName}())) {
                violations.add(ConstraintViolationImpl.of(
                        "${constraint.message}",
                        "${constraint.messageTemplate}",
                        "${property.name}",
                        bean.${property.getterName}(),
                        bean));
            }
        }
</#list>
<#if property.cascaded>
        {
            ${property.returnType} _nested = bean.${property.getterName}();
            if (_nested != null) {
                for (ConstraintViolation<?> _v : ${property.cascadedValidatorFqn}.INSTANCE.validate(_nested, _groups.toArray(new Class<?>[0]))) {
                    violations.add(ConstraintViolationImpl.of(
                            _v.getMessage(),
                            _v.getMessageTemplate(),
                            "${property.name}." + _v.getPropertyPath().toString(),
                            _v.getInvalidValue(),
                            bean));
                }
            }
        }
</#if>
    }
</#list>
}
