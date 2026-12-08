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
package org.xwiki.contrib.guidedtour.test.po;

import org.openqa.selenium.Keys;
import org.xwiki.annotation.test.po.AnnotatableViewPage;
import org.xwiki.test.ui.po.ViewPage;

/**
 * The current page, viewed with its annotations.
 *
 * @version $Id$
 * @since 0.2
 */
public class AnnotatablePage extends AnnotatableViewPage
{
    /**
     * Create the page object for the current page.
     */
    public AnnotatablePage()
    {
        super(new ViewPage());
    }

    /**
     * Select the first occurrence of the given text in the content of the page. The parent class searches the text
     * with {@code window.find()}, which starts from the focused element: while a guided tour step is displayed, that's
     * a button of the step, after the content, so the text isn't selected. That button also loses the focus, so that
     * the keys pressed next go to the page rather than to the step.
     *
     * @param text the text to select, within a single text node of the content
     */
    @Override
    public void selectText(String text)
    {
        getDriver().executeScript("""
            const text = arguments[0];
            document.activeElement?.blur();
            const walker = document.createTreeWalker(document.getElementById('xwikicontent'), NodeFilter.SHOW_TEXT);
            while (walker.nextNode()) {
              const index = walker.currentNode.textContent.indexOf(text);
              if (index >= 0) {
                const range = document.createRange();
                range.setStart(walker.currentNode, index);
                range.setEnd(walker.currentNode, index + text.length);
                window.getSelection().removeAllRanges();
                window.getSelection().addRange(range);
                return;
              }
            }""", text);
    }

    /**
     * Press the shortcut that opens the annotation form for the selected text. The parent class sends it to the body
     * of the page, which can lose the selection; it's sent to the focused element instead, and reaches the document
     * from there.
     */
    @Override
    public void simulateCTRL_M()
    {
        Keys modifier = "Mac OS X".equals(System.getProperty("os.name")) ? Keys.COMMAND : Keys.CONTROL;
        getDriver().createActions().keyDown(modifier).sendKeys("m").keyUp(modifier).perform();
    }
}
