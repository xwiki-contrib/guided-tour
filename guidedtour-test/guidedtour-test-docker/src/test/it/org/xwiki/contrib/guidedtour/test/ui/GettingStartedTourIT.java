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

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Keys;
import org.xwiki.ckeditor.test.po.AutocompleteDropdown;
import org.xwiki.ckeditor.test.po.CKEditor;
import org.xwiki.ckeditor.test.po.RichTextAreaElement;
import org.xwiki.contrib.guidedtour.test.po.AnnotatablePage;
import org.xwiki.contrib.guidedtour.test.po.OpenedCommentForm;
import org.xwiki.contrib.guidedtour.test.po.TourStepPopover;
import org.xwiki.contrib.guidedtour.test.po.TourWidget;
import org.xwiki.flamingo.skin.test.po.AttachmentsPane;
import org.xwiki.model.reference.AttachmentReference;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.ObjectPropertyReference;
import org.xwiki.model.reference.ObjectReference;
import org.xwiki.rest.model.jaxb.Page;
import org.xwiki.rest.model.jaxb.Property;
import org.xwiki.test.docker.junit5.TestConfiguration;
import org.xwiki.test.docker.junit5.UITest;
import org.xwiki.test.ui.TestUtils;
import org.xwiki.test.ui.po.CommentElement;
import org.xwiki.test.ui.po.CommentsTab;
import org.xwiki.test.ui.po.CreatePagePage;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.xwiki.contrib.guidedtour.test.po.TourTaskStatus.DONE;

/**
 * Verify the tasks of the Getting Started tour, installed with the application. The tasks run one after the other, as
 * a standard user, on the tutorial page that the first task creates.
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
class GettingStartedTourIT extends AbstractGuidedTourIT
{
    private static final DocumentReference TUTORIAL_PAGE =
        new DocumentReference("xwiki", List.of("Sandbox", "Tutorial page"), "WebHome");

    private static final String LOGO = "xwiki-logo.png";

    /**
     * The "Create a page" task creates the tutorial page of the user from the template that it offers in the Sandbox,
     * with the image that the next tasks use attached.
     */
    @Test
    @Order(1)
    void createTutorialPage(TestUtils setup) throws Exception
    {
        // The Sandbox of the standard flavor, where the task starts.
        this.guidedTour.createPage(new DocumentReference("xwiki", "Sandbox", "WebHome"), "", "Sandbox");

        // The tasks show the WYSIWYG editor, which is the default editor of the standard flavor.
        this.guidedTour.createUserAndLogin("GuidedTourTutorialUser", "editor", "Wysiwyg");
        setup.gotoPage("Main", "WebHome");

        new TourWidget().clickTask("CreatePage");
        TourStepPopover popover = new TourStepPopover().waitForStep("Welcome to XWiki! This tour shows you the basics."
            + " You start by creating your own tutorial page in the Sandbox. Move between steps with the Next and"
            + " Previous buttons, or with the arrow keys.");
        popover.clickNext();
        popover.waitForStep("Click Create to add a new page.").clickHighlightedElementAndWaitForPageReload();

        popover.waitForStep("This is the title of your new page. Type one that includes your name, for example"
            + " \"Tutorial page of Alice\", then go to the next step.");
        CreatePagePage createPage = new CreatePagePage();
        String templateProvider = "GuidedTour.Tours.GettingStarted.Code.TutorialPageTemplateProvider";
        assertThat(createPage.getAvailableTemplates(), hasItem(templateProvider));
        createPage.getDocumentPicker().setTitle("Tutorial page");
        popover.clickNext();
        popover.waitForStep("Select the Guided Tour template.");
        createPage.setTemplate(templateProvider);
        popover.waitForStep("Click Create.").clickHighlightedElementAndWaitForPageReload();
        popover.waitForStep("This is the editor, where you write your page's content. You can change it now or later."
            + " Feel free to look around, and when you're done, click Next to continue the tour!");
        popover.clickNext();
        popover.waitForStep("Click Done to save your page.").clickHighlightedElementAndWaitForPageReload();
        popover.waitForStep("Congratulations, you created your tutorial page! The next tasks happen on this page.");

        assertTrue(setup.rest().exists(new AttachmentReference(LOGO, TUTORIAL_PAGE)));
    }

    /**
     * The "Leave a comment" task opens the comment form of the tutorial page and publishes the comment written in it.
     */
    @Test
    @Order(2)
    void leaveComment(TestUtils setup)
    {
        TourStepPopover popover = startTask(setup, "LeaveComment", "leave a comment on", "go to");
        popover.waitForStep("The Comments section is where you discuss the page with other users. Click Comment to"
            + " write a new comment.").clickHighlightedElement();

        popover.waitForStep("Write your comment, then go to the next step.");
        OpenedCommentForm.newComment().addToContentField("Thanks for the tour!");
        popover.clickNext();
        popover.waitForStep("Click Add comment to publish it.").clickHighlightedElement();

        popover.waitForStep("Well done, you left your first comment!");
        endTask(popover, "LeaveComment");
        assertThat(new CommentsTab().getComments().stream().map(CommentElement::getContent).toList(),
            hasItem("Thanks for the tour!"));
    }

    /**
     * The "Add an annotation" task annotates the text selected on the tutorial page, then goes from the annotation
     * listed with the comments back to the annotated text.
     */
    @Test
    @Order(3)
    void addAnnotation(TestUtils setup) throws Exception
    {
        TourStepPopover popover = startTask(setup, "AddAnnotation", "annotate some text of", "continue to");
        popover.waitForStep("Select some text of your tutorial page and press Ctrl + M (Cmd + M on Mac) to annotate it."
            + " Once the annotation form is open, go to the next step.");
        new AnnotatablePage().beginAddAnnotation("open source wiki platform");
        popover.clickNext();

        popover.waitForStep("Write your annotation, then continue to the next step.");
        OpenedCommentForm.newAnnotation().addToContentField("XWiki is also a development platform.");
        popover.clickNext();
        popover.waitForStep("Click Add annotation.").clickHighlightedElement();

        popover.waitForStep("Your annotation is listed in the Comments section, below the text it annotates.");
        popover.clickNext();
        popover.waitForStep("Click the quoted text above your annotation to go back to the annotated text.")
            .clickHighlightedElement();

        popover.waitForStep("Well done, you added your first annotation!");
        endTask(popover, "AddAnnotation");
        // The annotation is saved as a comment of the page, after the one left by the previous task.
        ObjectReference annotation = new ObjectReference("XWiki.XWikiComments[1]", TUTORIAL_PAGE);
        assertEquals("open source wiki platform",
            setup.rest().<Property>get(new ObjectPropertyReference("selection", annotation)).getValue());
        assertThat(setup.rest().<Property>get(new ObjectPropertyReference("comment", annotation)).getValue(),
            containsString("XWiki is also a development platform."));
    }

    /**
     * The "Upload an attachment" task opens the attachments of the tutorial page and uploads a file to it.
     */
    @Test
    @Order(4)
    void uploadAttachment(TestUtils setup, TestConfiguration testConfiguration) throws Exception
    {
        TourStepPopover popover = startTask(setup, "UploadAttachment", "attach a file to", "go to");
        popover.waitForStep("The Attachments section lists the files attached to the page. Click Attachments to open"
            + " it.").clickHighlightedElement();

        popover.waitForStep("Click Browse and choose a file from your computer. Once it is uploaded, continue to the"
            + " next step.");
        AttachmentsPane attachments = new AttachmentsPane();
        attachments.setFileToUpload(new File(testConfiguration.getBrowser().getTestResourcesPath(),
            "GettingStartedTourIT/notes.txt").getAbsolutePath());
        attachments.waitForUploadToFinish("notes.txt");
        popover.clickNext();

        popover.waitForStep("Well done, you attached your first file!");
        endTask(popover, "UploadAttachment");
        assertTrue(setup.rest().exists(new AttachmentReference("notes.txt", TUTORIAL_PAGE)));
    }

    /**
     * The "Edit a page" task edits the tutorial page to insert a macro, a mention and the image attached to the page,
     * from the quick actions of the WYSIWYG editor, and saves it.
     */
    @Test
    @Order(5)
    void editPage(TestUtils setup) throws Exception
    {
        TourStepPopover popover =
            startTask(setup, "EditPage", "insert a macro, mention a user and insert an image on", "continue to");
        popover.waitForStep("Click Edit to change the content of your tutorial page.").clickHighlightedElement();

        popover.waitForStep("Insert a macro: type /info and select the Info Box macro. You can then change the text of"
            + " the info box. When you're done, go to the next step.");
        RichTextAreaElement textArea = new CKEditor("content").waitToLoad().getRichTextArea();
        // Insert the macro in a new paragraph, at the end of the page. The keys that follow a key combination are
        // sent separately, since Firefox keeps the modifier pressed until the end of the keys sent at once.
        textArea.click();
        textArea.sendKeys(Keys.chord(Keys.CONTROL, Keys.END));
        textArea.sendKeys(Keys.ENTER, "/inf");
        insertSelectedItem(textArea, "/inf", "Info Box");
        popover.clickNext();

        popover.waitForStep("Mention a user: type @ and select a user to mention. They get a notification once you save"
            + " the page. When you're done, continue to the next step.");
        // Mention the user in a new paragraph, at the start of the page.
        textArea.click();
        textArea.sendKeys(Keys.chord(Keys.CONTROL, Keys.HOME));
        textArea.sendKeys(Keys.ENTER, Keys.UP, "Thanks @Guided");
        insertSelectedItem(textArea, "@Guided", "GuidedTourTutorialUser");
        popover.clickNext();

        popover.waitForStep("Insert an image: type /image and select Image in the Content section. Select the image of"
            + " your page, or upload one, and insert it, then go to the next step.");
        // Insert the image in a new paragraph, at the start of the page.
        textArea.click();
        textArea.sendKeys(Keys.chord(Keys.CONTROL, Keys.HOME));
        textArea.sendKeys(Keys.ENTER, Keys.UP, "/image");
        insertSelectedItem(textArea, "/image", "Image");
        textArea.sendKeys("xwiki-logo");
        insertSelectedItem(textArea, "img::xwiki-logo", LOGO);
        popover.clickNext();

        popover.waitForStep("Click Done to save your changes.").clickHighlightedElement();
        popover.waitForStep("Well done, you inserted a macro, a mention and an image!");
        endTask(popover, "EditPage");
        String content = setup.rest().<Page>get(TUTORIAL_PAGE).getContent();
        assertThat(content, containsString("{{info}}"));
        assertThat(content, containsString("{{mention reference=\"XWiki.GuidedTourTutorialUser\""));
        assertThat(content, containsString("[[image:" + LOGO));
    }

    /**
     * The "View differences between 2 versions of the page" task opens the history of the tutorial page and compares
     * its last two versions, the one created by the first task and the one saved by the previous task.
     */
    @Test
    @Order(6)
    void compareVersions(TestUtils setup)
    {
        TourStepPopover popover = startTask(setup, "CompareVersions", "compare 2 versions of", "go to");
        popover.waitForStep("The History section lists the versions of the page. Click History to open it.")
            .clickHighlightedElement();
        popover.waitForStep("Click Compare selected versions to see what changed between the last two versions of the"
            + " page.").clickHighlightedElementAndWaitForPageReload();

        popover.waitForStep("These are the changes between the two versions. You finished the Getting Started tour!");
        endTask(popover, "CompareVersions");
        this.guidedTour.deleteAfterTest(TUTORIAL_PAGE);
    }

    /**
     * Start a task from the widget on the tutorial page, and go past its introduction.
     *
     * @param setup the test utilities
     * @param taskId the id of the task
     * @param action what the user does in the task, as written in its introduction
     * @param goToNextStep how the introduction asks to go to the next step, "go to" or "continue to"
     * @return the popover, on the step after the introduction
     */
    private TourStepPopover startTask(TestUtils setup, String taskId, String action, String goToNextStep)
    {
        setup.gotoPage(TUTORIAL_PAGE);
        new TourWidget().clickTask(taskId);
        TourStepPopover popover = new TourStepPopover().waitForStep("In this task, you " + action
            + " the tutorial page you created in the \"Create a page\" task. If another page is open, go to your"
            + " tutorial page first, then " + goToNextStep + " the next step.");
        popover.clickNext();
        return popover;
    }

    /**
     * End the task from its last step, and wait until the widget shows it as done.
     *
     * @param popover the popover, on the last step of the task
     * @param taskId the id of the task
     */
    private void endTask(TourStepPopover popover, String taskId)
    {
        popover.clickDone();
        new TourWidget().waitUntilTaskStatus(taskId, DONE);
    }

    /**
     * Wait until the quick action or suggestion matching the text typed in the editor is selected, then insert it.
     *
     * @param textArea the rich text area of the editor
     * @param query the text typed in the editor, as shown by the drop down of the suggestions
     * @param label the label of the expected suggestion
     */
    private void insertSelectedItem(RichTextAreaElement textArea, String query, String label)
    {
        AutocompleteDropdown dropdown = new AutocompleteDropdown().waitForItemSelected(query, label);
        textArea.sendKeys(Keys.ENTER);
        dropdown.waitForItemSubmitted();
        textArea.waitUntilContentEditable();
    }
}
