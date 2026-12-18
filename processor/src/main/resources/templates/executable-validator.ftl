<#-- processor/src/main/resources/templates/executable-validator.ftl -->
<#import "checks.ftl" as c>
<#if packageName?has_content>
package ${packageName};

</#if>

import org.treblereel.gwt.jakarta.validation.PropertyPathImpl;
import org.treblereel.gwt.jakarta.validation.ValidationContext;

/**
 * Validates the arguments and results of the methods of {@link ${beanType}}; each method throws
 * a {@code jakarta.validation.ConstraintViolationException} with the violations it found.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public final class ${validatorName} {
<#if userMessages>

    static {
        org.treblereel.gwt.jakarta.validation.ApplicationMessages.load();
    }
</#if>

    private ${validatorName}() {
    }
<#list methods as m>
<#if m.parametersMethod??>

    public static void ${m.parametersMethod}(${beanType} bean<#list m.parameters as p>, ${p.type} p${p.index}</#list>) {
        ValidationContext<${beanType}> _ctx = ValidationContext.forParameters(bean, new Object[] {<#list m.parameters as p>p${p.index}<#sep>, </#sep></#list>});
        PropertyPathImpl _method = PropertyPathImpl.root().method("${m.name}"<#list m.parameterClasses as type>, ${type}.class</#list>);
<#list m.parameters as p>
<#if p.validated>
        ${m.parametersMethod}_${p.index}(bean, p${p.index}, _ctx, _method.parameter("${p.name}", ${p.index}));
</#if>
</#list>
        _ctx.throwIfInvalid();
    }
<#list m.parameters as p>
<#if p.validated>

    private static void ${m.parametersMethod}_${p.index}(${beanType} bean, ${p.type} value, ValidationContext<?> _ctx, PropertyPathImpl _path) {
<@c.constraints list=p.constraints value="value" node="_path" leaf="bean"/>
<#if p.cascaded>
<@c.cascade kind=p.cascadeKind target=p.cascadedValidatorFqn + ".INSTANCE" elementType=p.elementType value="value" node="_path"/>
</#if>
    }
</#if>
</#list>
</#if>
<#if m.returnValueMethod??>

    public static void ${m.returnValueMethod}(${beanType} bean, ${m.returnValue.type} value) {
        ValidationContext<${beanType}> _ctx = ValidationContext.forReturnValue(bean, value);
        PropertyPathImpl _path = PropertyPathImpl.root().method("${m.name}"<#list m.parameterClasses as type>, ${type}.class</#list>).returnValue();
<@c.constraints list=m.returnValue.constraints value="value" node="_path" leaf="bean"/>
<#if m.returnValue.cascaded>
<@c.cascade kind=m.returnValue.cascadeKind target=m.returnValue.cascadedValidatorFqn + ".INSTANCE" elementType=m.returnValue.elementType value="value" node="_path"/>
</#if>
        _ctx.throwIfInvalid();
    }
</#if>
</#list>
}
