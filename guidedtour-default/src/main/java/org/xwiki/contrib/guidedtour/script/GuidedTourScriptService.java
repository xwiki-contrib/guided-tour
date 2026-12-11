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

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.xwiki.component.annotation.Component;
import org.xwiki.contrib.guidedtour.api.dtos.TaskDTO;
import org.xwiki.contrib.guidedtour.api.enums.TourProperty;
import org.xwiki.contrib.guidedtour.api.exceptions.InvalidIdException;
import org.xwiki.contrib.guidedtour.internal.TasksManager;
import org.xwiki.contrib.guidedtour.internal.ToursManager;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.query.QueryException;
import org.xwiki.script.service.ScriptService;
import org.xwiki.stability.Unstable;

import com.xpn.xwiki.XWikiException;

/**
 * Default script service for Guided tour application.
 *
 * @version $Id$
 * @since 0.2
 */
@Component
@Named("guidedtour")
@Singleton
@Unstable
public class GuidedTourScriptService implements ScriptService
{
    @Inject
    private TasksManager tasksManager;

    @Inject
    private ToursManager toursManager;

    @Inject
    private Logger logger;

    /**
     * Get the list of tasks for a given tour and filter them by the given title.
     *
     * @param tourId the id of the tour
     * @param searchedTitle the title to filter the tasks by
     * @return the list of tasks for the given tour and filtered by the given title
     * @throws QueryException if an error occurs while executing the query
     * @throws XWikiException if there is an error while interacting with the XWiki API
     * @throws InvalidIdException if the tour with the given id does not exist
     */
    public List<TaskDTO> getTourTasks(String tourId, String searchedTitle)
        throws QueryException, XWikiException, InvalidIdException
    {
        return this.tasksManager.getAllTasks(tourId, searchedTitle);
    }

    /**
     * Get the references of all the tours the current user can view, excluding the tour template. The tour documents
     * aren't loaded, so it's cheaper than loading the tours when only their references or their number are needed.
     *
     * @param onlyActive {@code true} to only retrieve the active tours, {@code false} to retrieve all of them
     * @return the references of the tours
     * @throws QueryException if an error occurs while executing the query
     * @since 0.2
     */
    public List<DocumentReference> getAllTourReferences(boolean onlyActive) throws QueryException
    {
        return this.toursManager.getTourReferences(onlyActive ? Map.of(TourProperty.IS_ACTIVE, true) : Map.of());
    }

    /**
     * Check whether there is at least one available tour, i.e. an active tour with at least one active task that has
     * steps, that the current user can view. The guided tour widget is only loaded when there is one.
     *
     * @return {@code true} if there is at least one available tour, {@code false} otherwise, including when the check
     *     fails, so that a failure doesn't break the pages that call it
     * @since 0.2
     */
    public boolean hasAvailableTours()
    {
        try {
            return this.toursManager.hasAvailableTours();
        } catch (QueryException e) {
            this.logger.warn("Failed to check whether there are available guided tours. Root cause is [{}].",
                ExceptionUtils.getRootCauseMessage(e));
            return false;
        }
    }
}
