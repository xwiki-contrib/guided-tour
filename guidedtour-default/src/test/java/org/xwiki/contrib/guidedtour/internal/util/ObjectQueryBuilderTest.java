/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.xwiki.contrib.guidedtour.internal.util;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.xwiki.contrib.guidedtour.api.enums.TourProperty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Test class for {@link ObjectQueryBuilder}.
 *
 * @version $Id$
 */
class ObjectQueryBuilderTest
{
    private static final String FROM = "select doc.fullName from XWikiDocument doc, BaseObject obj";

    private static final String WHERE = " where doc.fullName = obj.name";

    @Test
    void withoutFilter()
    {
        ObjectQueryBuilder builder = new ObjectQueryBuilder(FROM, WHERE).filter(Map.of());

        assertEquals(FROM + WHERE, builder.getStatement());
        assertEquals(Map.of(), builder.getParameters());
    }

    @Test
    void filters()
    {
        // The filters are added in the order of the properties, whatever the order of the map.
        ObjectQueryBuilder builder = new ObjectQueryBuilder(FROM, WHERE)
            .filter(Map.of(TourProperty.ORDER, 2L, TourProperty.IS_ACTIVE, true, TourProperty.TITLE, "Title"))
            .condition(" and doc.space = :space");

        assertEquals(FROM + ", StringProperty prop0, IntegerProperty prop1, LongProperty prop2" + WHERE
            + " and obj.id = prop0.id.id and prop0.id.name = :prop0Name and prop0.value = :prop0Value"
            + " and obj.id = prop1.id.id and prop1.id.name = :prop1Name and prop1.value = :prop1Value"
            + " and obj.id = prop2.id.id and prop2.id.name = :prop2Name and prop2.value = :prop2Value"
            + " and doc.space = :space", builder.getStatement());
        // A boolean is stored as an integer.
        assertEquals(Map.of("prop0Name", "title", "prop0Value", "Title", "prop1Name", "isActive", "prop1Value", 1,
            "prop2Name", "order", "prop2Value", 2L), builder.getParameters());
    }

    @Test
    void orderBy()
    {
        ObjectQueryBuilder builder = new ObjectQueryBuilder(FROM, WHERE).orderBy(TourProperty.ORDER)
            .filter(TourProperty.IS_ACTIVE, true).orderBy(TourProperty.TITLE);

        // The order clause stays at the end, whatever the order of the calls.
        assertEquals(FROM + ", LongProperty prop0, IntegerProperty prop1, StringProperty prop2" + WHERE
            + " and obj.id = prop0.id.id and prop0.id.name = :prop0Name"
            + " and obj.id = prop1.id.id and prop1.id.name = :prop1Name and prop1.value = :prop1Value"
            + " and obj.id = prop2.id.id and prop2.id.name = :prop2Name"
            + " order by prop0.value asc, prop2.value asc", builder.getStatement());
        assertEquals(Map.of("prop0Name", "order", "prop1Name", "isActive", "prop1Value", 1, "prop2Name", "title"),
            builder.getParameters());
    }

    @Test
    void falseBooleanFilter()
    {
        ObjectQueryBuilder builder = new ObjectQueryBuilder(FROM, WHERE).filter(TourProperty.IS_ACTIVE, false);

        assertEquals(0, builder.getParameters().get("prop0Value"));
    }

    @Test
    void unsupportedFilter()
    {
        ObjectQueryBuilder builder = new ObjectQueryBuilder(FROM, WHERE);

        IllegalArgumentException exception =
            assertThrows(IllegalArgumentException.class, () -> builder.filter(TourProperty.DESCRIPTION, "text"));
        assertEquals("Querying on [DESCRIPTION] isn't supported.", exception.getMessage());
    }
}
