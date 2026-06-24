package org.treblereel.gwt.jakarta.validation;

import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;

import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.*;

class PropertyPathImplTest {

    @Test
    void toStringReturnsPropertyName() {
        PropertyPathImpl path = new PropertyPathImpl("title");
        assertEquals("title", path.toString());
    }

    @Test
    void iteratorReturnsSingleNode() {
        PropertyPathImpl path = new PropertyPathImpl("author");
        Iterator<Path.Node> iterator = path.iterator();
        assertTrue(iterator.hasNext());
        Path.Node node = iterator.next();
        assertEquals("author", node.getName());
        assertEquals(ElementKind.PROPERTY, node.getKind());
        assertFalse(node.isInIterable());
        assertNull(node.getIndex());
        assertNull(node.getKey());
        assertFalse(iterator.hasNext());
    }
}
