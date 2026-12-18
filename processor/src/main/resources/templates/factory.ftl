<#if packageName?has_content>
package ${packageName};
</#if>

import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ValidationException;

public class ${factoryName}Impl implements ${factoryName} {

    public static final ${factoryName}Impl INSTANCE = new ${factoryName}Impl();

    @SuppressWarnings("unchecked")
    public <T> Set<ConstraintViolation<T>> validate(T bean) {
        if (bean == null) {
            throw new IllegalArgumentException("The object to validate must not be null");
        }
<#list beans as b>
        if (bean instanceof ${b.qualifiedName}) {
            return (Set) ${b.validatorQualifiedName}.INSTANCE.validate((${b.qualifiedName}) bean);
        }
</#list>
        throw new ValidationException("No validator registered for: " + bean.getClass().getName());
    }
}
