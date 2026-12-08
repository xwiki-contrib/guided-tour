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
package org.xwiki.contrib.guidedtour.test.ui;

import org.junit.jupiter.api.Nested;
import org.xwiki.test.docker.junit5.UITest;

/**
 * All UI tests for the Tour feature.
 *
 * @version $Id$
 */
@UITest(
    properties = {
        // The mentions of the "Edit a page" task need the notification filters, see the configuration of MentionsIT in
        // xwiki-platform.
        "xwikiDbHbmCommonExtraMappings=notification-filter-preferences.hbm.xml"
    },
    extraJARs = {
        // A JAR contributing a Hibernate mapping file can't be installed as an extension, see XWIKI-19932.
        "org.xwiki.platform:xwiki-platform-notifications-filters-default",
        // The Solr store can't be installed as an extension, see XWIKI-21594.
        "org.xwiki.platform:xwiki-platform-eventstream-store-solr",
        // The Solr store brings the annotation core, whose storage has to be next to it, for the annotations of the
        // "Add an annotation" task.
        "org.xwiki.platform:xwiki-platform-annotation-io",
        // The notifications REST endpoints have to be registered before XWikiJaxRsApplication is initialized.
        "org.xwiki.platform:xwiki-platform-notifications-rest"
    },
    resolveExtraJARs = true
)
class AllIT
{
    @Nested
    class NestedTaskProgressionIT extends TaskProgressionIT
    {
    }

    @Nested
    class NestedTourWidgetIT extends TourWidgetIT
    {
    }

    @Nested
    class NestedTourAdministrationIT extends TourAdministrationIT
    {
    }

    @Nested
    class NestedGettingStartedTourIT extends GettingStartedTourIT
    {
    }
}
