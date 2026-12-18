<#-- processor/src/main/resources/templates/validator.ftl -->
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
<#list property.constraints as constraint>
        if (<#list constraint.groups as g>_ctx.isActive(${g}.class)<#sep> || </#sep></#list>) {
            ${constraint.validatorQualifiedName} validator = new ${constraint.validatorQualifiedName}();
<#if constraint.hasInitialize>
            validator.initialize(${constraint.initArgsString});
</#if>
<#if constraint.usesContext>
            org.treblereel.gwt.jakarta.validation.ConstraintValidatorContextImpl _cvContext =
                    new org.treblereel.gwt.jakarta.validation.ConstraintValidatorContextImpl(
                            "${constraint.messageTemplate}", bean.${property.getterName}()<#list constraint.attributes as a>, "${a}"</#list>);
            if (!validator.isValid(bean.${property.getterName}(), _cvContext)) {
                java.util.List<String> _templates = _cvContext.getMessageTemplates();
                java.util.List<String> _messages = _cvContext.getMessages();
                for (int _i = 0; _i < _templates.size(); _i++) {
                    _ctx.addViolation(_messages.get(_i), _templates.get(_i),
                            _path.property("${property.name}"), bean.${property.getterName}(), bean);
                }
            }
<#else>
            if (!validator.isValid(bean.${property.getterName}())) {
                _ctx.addViolation(org.treblereel.gwt.jakarta.validation.Messages.interpolate(
                        "${constraint.messageTemplate}", bean.${property.getterName}()<#list constraint.attributes as a>, "${a}"</#list>),
                        "${constraint.messageTemplate}",
                        _path.property("${property.name}"), bean.${property.getterName}(), bean);
            }
</#if>
        }
</#list>
<#if property.cascaded>
<#assign target = property.cascadedValidatorFqn + ".INSTANCE">
<#assign elementType = property.returnType>
<#if property.cascadeKind == "BEAN">
        ${elementType} _nested = bean.${property.getterName}();
        if (_nested != null) {
            ${target}.validateInto(_nested, _ctx, _path.property("${property.name}"));
        }
<#elseif property.cascadeKind == "LIST" || property.cascadeKind == "ITERABLE">
        java.lang.Iterable<?> _nested = bean.${property.getterName}();
        if (_nested != null) {
            PropertyPathImpl _container = _path.property("${property.name}");
            int _i = 0;
            for (Object _element : _nested) {
                if (_element != null) {
                    ${target}.validateInto((${elementType}) _element, _ctx, <#if property.cascadeKind == "LIST">_container.atIndex(_i)<#else>_container.inIterable()</#if>);
                }
                _i++;
            }
        }
<#elseif property.cascadeKind == "ARRAY">
        Object[] _nested = bean.${property.getterName}();
        if (_nested != null) {
            PropertyPathImpl _container = _path.property("${property.name}");
            for (int _i = 0; _i < _nested.length; _i++) {
                if (_nested[_i] != null) {
                    ${target}.validateInto((${elementType}) _nested[_i], _ctx, _container.atIndex(_i));
                }
            }
        }
<#elseif property.cascadeKind == "MAP">
        java.util.Map<?, ?> _nested = bean.${property.getterName}();
        if (_nested != null) {
            PropertyPathImpl _container = _path.property("${property.name}");
            for (java.util.Map.Entry<?, ?> _entry : _nested.entrySet()) {
                if (_entry.getValue() != null) {
                    ${target}.validateInto((${elementType}) _entry.getValue(), _ctx, _container.atKey(_entry.getKey()));
                }
            }
        }
<#elseif property.cascadeKind == "OPTIONAL">
        java.util.Optional<?> _nested = bean.${property.getterName}();
        if (_nested != null && _nested.isPresent()) {
            ${target}.validateInto((${elementType}) _nested.get(), _ctx, _path.property("${property.name}"));
        }
</#if>
</#if>
    }
</#list>
}
