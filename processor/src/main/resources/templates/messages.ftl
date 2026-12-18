<#-- processor/src/main/resources/templates/messages.ftl -->
package org.treblereel.gwt.jakarta.validation;

/** Entries of ValidationMessages.properties; generated validators call {@link #load()}. */
public final class ApplicationMessages {

    static {
        Messages.add(
<#list entries as e>
                ${e}<#sep>,</#sep>
</#list>
        );
    }

    private ApplicationMessages() {
    }

    /** Does nothing; calling it adds the entries once, when the class is initialized. */
    public static void load() {
    }
}
