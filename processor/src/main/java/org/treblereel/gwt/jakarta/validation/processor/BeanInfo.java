package org.treblereel.gwt.jakarta.validation.processor;

import javax.lang.model.element.TypeElement;
import java.util.List;

public class BeanInfo {

    private final TypeElement typeElement;
    private final String packageName;
    private final String simpleName;
    private final List<PropertyInfo> properties;

    public BeanInfo(TypeElement typeElement, String packageName,
                    String simpleName, List<PropertyInfo> properties) {
        this.typeElement = typeElement;
        this.packageName = packageName;
        this.simpleName = simpleName;
        this.properties = properties;
    }

    public TypeElement getTypeElement() { return typeElement; }
    public String getPackageName() { return packageName; }
    public String getSimpleName() { return simpleName; }
    public List<PropertyInfo> getProperties() { return properties; }
    public String getQualifiedName() {
        return packageName.isEmpty() ? simpleName : packageName + "." + simpleName;
    }
}
