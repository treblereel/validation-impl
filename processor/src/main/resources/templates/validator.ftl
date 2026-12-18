<#-- processor/src/main/resources/templates/validator.ftl -->
<#import "checks.ftl" as c>
<#if packageName?has_content>
package ${packageName};

</#if>

import org.treblereel.gwt.jakarta.validation.AbstractValidator;
import org.treblereel.gwt.jakarta.validation.PropertyPathImpl;
import org.treblereel.gwt.jakarta.validation.ValidationContext;

public class ${validatorName} extends AbstractValidator<${beanType}> {

    public static final ${validatorName} INSTANCE = new ${validatorName}();
<#if userMessages>

    static {
        org.treblereel.gwt.jakarta.validation.ApplicationMessages.load();
    }
</#if>

    @Override
    protected void doValidate(${beanType} bean, ValidationContext<?> _ctx, PropertyPathImpl _path) {
<#list properties as property>
        ${property.methodName}(bean, _ctx, _path);
</#list>
    }
<#list properties as property>

    private void ${property.methodName}(${beanType} bean, ValidationContext<?> _ctx, PropertyPathImpl _path) {
<@c.constraints list=property.constraints value="bean.${property.getterName}()" node="_path.property(\"${property.name}\")" leaf="bean"/>
<#if property.cascaded>
<@c.cascade kind=property.cascadeKind target=property.cascadedValidatorFqn + ".INSTANCE" elementType=property.returnType value="bean.${property.getterName}()" node="_path.property(\"${property.name}\")"/>
</#if>
    }
</#list>
}
