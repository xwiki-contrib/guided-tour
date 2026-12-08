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

import org.openqa.selenium.By;
import org.xwiki.test.ui.po.CommentForm;

/**
 * A form to write a comment or an annotation, once opened and ready to be typed in. Its editor is a text area, or the
 * WYSIWYG editor when it's installed. The form is never opened from here: while a guided tour step highlights the
 * form, clicking the button that opens it would go to the backdrop of the step, and ask to stop the task.
 *
 * @version $Id$
 * @since 0.2
 */
public final class OpenedCommentForm extends CommentForm
{
    /**
     * Returns {@code true} once the field to type in is ready: a text area, unless the WYSIWYG editor replaces it, in
     * which case its editing area has to be editable. Typing earlier can make the browser click the editing area to
     * focus it, which may land on the backdrop of the step.
     */
    private static final String EDITOR_READY_SCRIPT = """
        const form = document.querySelector(arguments[0]);
        const textArea = form?.querySelector('textarea');
        if (textArea && !textArea.classList.contains('ckeditor-textarea')) {
          return textArea.offsetParent !== null;
        }
        return !!form?.querySelector('iframe.cke_wysiwyg_frame')?.contentDocument?.body?.isContentEditable;
        """;

    private OpenedCommentForm(String formSelector)
    {
        super(By.cssSelector(formSelector));
        getDriver().waitUntilCondition(driver -> Boolean.TRUE.equals(
            getDriver().executeScript(EDITOR_READY_SCRIPT, formSelector)));
        // Click the field, as the user does before typing: while a guided tour step is displayed, the focus is on the
        // close button of the step, which the space typed in the text would press.
        getDriver().findElement(By.cssSelector(formSelector))
            .findElement(By.cssSelector("iframe.cke_wysiwyg_frame, textarea:not(.ckeditor-textarea)")).click();
    }

    /**
     * @return the form to write a new comment, once ready
     */
    public static OpenedCommentForm newComment()
    {
        return new OpenedCommentForm("#AddComment");
    }

    /**
     * @return the form to write an annotation on the selected text, once ready
     */
    public static OpenedCommentForm newAnnotation()
    {
        return new OpenedCommentForm(".annotation-box-create");
    }
}
