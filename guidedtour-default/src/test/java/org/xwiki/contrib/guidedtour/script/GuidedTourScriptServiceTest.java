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
package org.xwiki.contrib.guidedtour.script;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.xwiki.contrib.guidedtour.api.dtos.TaskDTO;
import org.xwiki.contrib.guidedtour.api.enums.TourProperty;
import org.xwiki.contrib.guidedtour.internal.TasksManager;
import org.xwiki.contrib.guidedtour.internal.ToursManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.query.QueryException;
import org.xwiki.test.LogLevel;
import org.xwiki.test.junit5.LogCaptureExtension;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Test class for {@link GuidedTourScriptService}.
 *
 * @version $Id$
 */
@ComponentTest
class GuidedTourScriptServiceTest
{
    private static final String TOUR_ID = "tourId";

    private static final String TITLE = "TiTlE";

    @RegisterExtension
    private LogCaptureExtension logCapture = new LogCaptureExtension(LogLevel.WARN);

    @InjectMockComponents
    private GuidedTourScriptService guidedTourScriptService;

    @MockComponent
    private TasksManager tasksManager;

    @MockComponent
    private ToursManager toursManager;

    @Test
    void getTourTasks() throws Exception
    {
        when(this.tasksManager.getAllTasks(TOUR_ID, TITLE)).thenReturn(List.of(new TaskDTO(), new TaskDTO()));
        List<TaskDTO> result = this.guidedTourScriptService.getTourTasks(TOUR_ID, TITLE);
        assertEquals(2, result.size());
    }

    @Test
    void getAllTourReferences() throws Exception
    {
        List<DocumentReference> tours = List.of(new DocumentReference("wiki", "Tours", "WebHome"));
        when(this.toursManager.getTourReferences(Map.of(TourProperty.IS_ACTIVE, true))).thenReturn(tours);
        assertSame(tours, this.guidedTourScriptService.getAllTourReferences(true));
    }

    @Test
    void hasAvailableTours() throws Exception
    {
        when(this.toursManager.hasAvailableTours()).thenReturn(true);
        assertTrue(this.guidedTourScriptService.hasAvailableTours());
    }

    @Test
    void hasAvailableToursWhenTheCheckFails() throws Exception
    {
        when(this.toursManager.hasAvailableTours()).thenThrow(new QueryException("Query failed", null, null));

        assertFalse(this.guidedTourScriptService.hasAvailableTours());
        assertEquals("Failed to check whether there are available guided tours. Root cause is "
            + "[QueryException: Query failed].", this.logCapture.getMessage(0));
    }
}
