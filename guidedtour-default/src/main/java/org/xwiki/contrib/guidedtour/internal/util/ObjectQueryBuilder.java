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

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import org.xwiki.contrib.guidedtour.api.enums.TourProperty;

/**
 * Builds an HQL query on documents holding an object, aliased {@code obj}, keeping only the objects whose properties
 * have the given values and sorting them by the given properties. Each filter and each sort joins the table storing
 * the value of the property and binds the name of the property, like xwiki-platform does.
 *
 * @version $Id$
 * @since 0.2
 */
public class ObjectQueryBuilder
{
    private static final String STRING_PROPERTY = "StringProperty";

    private static final String NAME_SUFFIX = "Name";

    private static final String VALUE_SUFFIX = "Value";

    private static final String SEPARATOR = ", ";

    // The table storing the value of each property that can be queried on, depending on its type in the classes.
    private static final Map<TourProperty, String> PROPERTY_TABLES = Map.of(
        // BooleanClass
        TourProperty.IS_ACTIVE, "IntegerProperty",
        // StringClass
        TourProperty.TITLE, STRING_PROPERTY,
        // NumberClass of type long
        TourProperty.ORDER, "LongProperty",
        // StaticListClass with a single value
        TourProperty.DEPENDS_ON, STRING_PROPERTY);

    private final StringBuilder from;

    private final StringBuilder where;

    private final StringBuilder order = new StringBuilder();

    private final Map<String, Object> parameters = new HashMap<>();

    private int joinCount;

    /**
     * @param from the select and from clauses of the query, declaring the object as {@code obj}
     * @param where the where clause of the query, starting with {@code where}
     */
    public ObjectQueryBuilder(String from, String where)
    {
        this.from = new StringBuilder(from);
        this.where = new StringBuilder(where);
    }

    /**
     * Keep only the objects whose properties have the given values.
     *
     * @param filters the values to keep, by property; a boolean value is stored as {@code 1} or {@code 0}
     * @return this builder
     * @throws IllegalArgumentException if a property can't be filtered on
     */
    public ObjectQueryBuilder filter(Map<TourProperty, Object> filters)
    {
        // Add the filters in a stable order, so that the same filters always build the same query.
        Map<TourProperty, Object> sortedFilters = new EnumMap<>(TourProperty.class);
        sortedFilters.putAll(filters);
        sortedFilters.forEach(this::filter);
        return this;
    }

    /**
     * Keep only the objects whose property has the given value.
     *
     * @param property the property to filter on
     * @param value the value to keep; a boolean value is stored as {@code 1} or {@code 0}
     * @return this builder
     * @throws IllegalArgumentException if the property can't be filtered on
     */
    public ObjectQueryBuilder filter(TourProperty property, Object value)
    {
        String alias = join(property);
        String valueParameter = alias + VALUE_SUFFIX;
        this.where.append(" and ").append(alias).append(".value = :").append(valueParameter);
        this.parameters.put(valueParameter, toStoredValue(value));
        return this;
    }

    /**
     * Sort the objects by the value of the given property, in ascending order, after the previous sorts. The objects
     * without this property are left out.
     *
     * @param property the property to sort on
     * @return this builder
     * @throws IllegalArgumentException if the property can't be sorted on
     */
    public ObjectQueryBuilder orderBy(TourProperty property)
    {
        String alias = join(property);
        this.order.append(this.order.isEmpty() ? " order by " : SEPARATOR).append(alias).append(".value asc");
        return this;
    }

    /**
     * Join the table storing the value of the given property of the object.
     *
     * @return the alias of the joined property
     */
    private String join(TourProperty property)
    {
        String table = PROPERTY_TABLES.get(property);
        if (table == null) {
            throw new IllegalArgumentException(String.format("Querying on [%s] isn't supported.", property));
        }
        String alias = "prop" + this.joinCount++;
        this.from.append(SEPARATOR).append(table).append(' ').append(alias);
        String nameParameter = alias + NAME_SUFFIX;
        this.where.append(" and obj.id = ").append(alias).append(".id.id and ").append(alias).append(".id.name = :")
            .append(nameParameter);
        this.parameters.put(nameParameter, property.getBaseKey());
        return alias;
    }

    private Object toStoredValue(Object value)
    {
        if (value instanceof Boolean booleanValue) {
            return booleanValue ? 1 : 0;
        }
        return value;
    }

    /**
     * Add a condition that isn't on a property value, e.g. on other objects of the document.
     *
     * @param condition the condition to add to the where clause, starting with {@code and}; it must not contain any
     *     value coming from the user, which must be bound instead
     * @return this builder
     */
    public ObjectQueryBuilder condition(String condition)
    {
        this.where.append(condition);
        return this;
    }

    /**
     * @return the statement of the query
     */
    public String getStatement()
    {
        return this.from.toString() + this.where + this.order;
    }

    /**
     * @return the parameters to bind for the filters and the sorts
     */
    public Map<String, Object> getParameters()
    {
        return this.parameters;
    }
}
