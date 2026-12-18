/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.treblereel.gwt.jakarta.validation.processor;

import com.google.gwt.junit.tools.GWTTestSuite;
import junit.framework.Test;

public class ValidationSuite {

    public static Test suite() {
        GWTTestSuite suite = new GWTTestSuite("Jakarta Validation GWT2 Tests");

        suite.addTestSuite(SimpleBeanValidatorTest.class);
        suite.addTestSuite(FullBeanValidatorTest.class);
        suite.addTestSuite(StringBeanValidatorTest.class);
        suite.addTestSuite(NumericBeanValidatorTest.class);
        suite.addTestSuite(CollectionBeanValidatorTest.class);
        suite.addTestSuite(PersonBeanValidatorTest.class);
        suite.addTestSuite(GroupBeanValidatorTest.class);
        suite.addTestSuite(CustomConstraintBeanValidatorTest.class);
        suite.addTestSuite(ValidatorFactoryTest.class);
        suite.addTestSuite(HierarchyValidatorTest.class);
        suite.addTestSuite(GraphValidatorTest.class);

        return suite;
    }
}
