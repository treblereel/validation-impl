<#-- Checks shared by bean and executable validators. value: the expression of the validated
     value; node: the expression of its path; leaf: the bean that declares the constraint.
     The enclosing method declares _ctx (ValidationContext). -->
<#macro constraints list value node leaf>
<#list list as constraint>
        if (<#list constraint.groups as g>_ctx.isActive(${g}.class)<#sep> || </#sep></#list>) {
            ${constraint.validatorQualifiedName} validator = new ${constraint.validatorQualifiedName}();
<#if constraint.hasInitialize>
            validator.initialize(${constraint.initArgsString});
</#if>
<#if constraint.usesContext>
            org.treblereel.gwt.jakarta.validation.ConstraintValidatorContextImpl _cvContext =
                    new org.treblereel.gwt.jakarta.validation.ConstraintValidatorContextImpl(
                            "${constraint.messageTemplate}", ${value}<#list constraint.attributes as a>, "${a}"</#list>);
            if (!validator.isValid(${value}, _cvContext)) {
                java.util.List<String> _templates = _cvContext.getMessageTemplates();
                java.util.List<String> _messages = _cvContext.getMessages();
                for (int _i = 0; _i < _templates.size(); _i++) {
                    _ctx.addViolation(_messages.get(_i), _templates.get(_i),
                            ${node}, ${value}, ${leaf});
                }
            }
<#else>
            if (!validator.isValid(${value})) {
                _ctx.addViolation(org.treblereel.gwt.jakarta.validation.Messages.interpolate(
                        "${constraint.messageTemplate}", ${value}<#list constraint.attributes as a>, "${a}"</#list>),
                        "${constraint.messageTemplate}",
                        ${node}, ${value}, ${leaf});
            }
</#if>
        }
</#list>
</#macro>
<#-- Cascades into the bean or the elements of the container: kind is BEAN, LIST, ITERABLE,
     ARRAY, MAP or OPTIONAL, target the validator instance, elementType the validated bean type. -->
<#macro cascade kind target elementType value node>
<#if kind == "BEAN">
        ${elementType} _nested = ${value};
        if (_nested != null) {
            ${target}.validateInto(_nested, _ctx, ${node});
        }
<#elseif kind == "LIST" || kind == "ITERABLE">
        java.lang.Iterable<?> _nested = ${value};
        if (_nested != null) {
            PropertyPathImpl _container = ${node};
            int _i = 0;
            for (Object _element : _nested) {
                if (_element != null) {
                    ${target}.validateInto((${elementType}) _element, _ctx, <#if kind == "LIST">_container.atIndex(_i)<#else>_container.inIterable()</#if>);
                }
                _i++;
            }
        }
<#elseif kind == "ARRAY">
        Object[] _nested = ${value};
        if (_nested != null) {
            PropertyPathImpl _container = ${node};
            for (int _i = 0; _i < _nested.length; _i++) {
                if (_nested[_i] != null) {
                    ${target}.validateInto((${elementType}) _nested[_i], _ctx, _container.atIndex(_i));
                }
            }
        }
<#elseif kind == "MAP">
        java.util.Map<?, ?> _nested = ${value};
        if (_nested != null) {
            PropertyPathImpl _container = ${node};
            for (java.util.Map.Entry<?, ?> _entry : _nested.entrySet()) {
                if (_entry.getValue() != null) {
                    ${target}.validateInto((${elementType}) _entry.getValue(), _ctx, _container.atKey(_entry.getKey()));
                }
            }
        }
<#elseif kind == "OPTIONAL">
        java.util.Optional<?> _nested = ${value};
        if (_nested != null && _nested.isPresent()) {
            ${target}.validateInto((${elementType}) _nested.get(), _ctx, ${node});
        }
</#if>
</#macro>
