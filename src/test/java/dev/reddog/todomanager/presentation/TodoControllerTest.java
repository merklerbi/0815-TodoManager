package dev.reddog.todomanager.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.reddog.todomanager.application.TodoService;
import dev.reddog.todomanager.domain.TodoItem;
import dev.reddog.todomanager.domain.TodoList;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
class TodoControllerTest {

  private static final Pattern CSRF_TOKEN = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"");
  private static final Pattern ITEM_PATH =
      Pattern.compile("href=\"(/lists/[a-f0-9-]+/items/[a-f0-9-]+)/edit\\?filter=all\"");

  @Autowired private MockMvc mvc;
  @Autowired private TodoService todos;

  @Test
  void runsCompleteCrudWorkflowWithRenderedFormsAndRedirects() throws Exception {
    var session = browser();
    String listPath = createdList(session, "  Weekly chores  ");
    assertThat(page(listPath, session)).contains("Weekly chores", "List created.", "No items yet.");

    mvc.perform(session.submit(listPath + "/rename").param("name", "Weekend chores"))
        .andExpect(status().isSeeOther())
        .andExpect(redirectedUrl(listPath));
    assertThat(page(listPath, session)).contains("Weekend chores", "List renamed.");

    mvc.perform(session.submit(listPath + "/items").param("title", "Wash towels"))
        .andExpect(status().isSeeOther())
        .andExpect(redirectedUrl(listPath));
    String listPage = page(listPath, session);
    assertThat(listPage).contains("Wash towels", "Item added.");
    String itemPath = extract(ITEM_PATH, listPage);
    mvc.perform(session.submit(listPath + "/items").param("title", "Buy bread"))
        .andExpect(status().isSeeOther());

    mvc.perform(
            session
                .submit(itemPath + "/completion")
                .param("completed", "true")
                .param("filter", "open"))
        .andExpect(status().isSeeOther())
        .andExpect(redirectedUrl(listPath + "?filter=open"));
    assertThat(page(listPath + "?filter=open", session))
        .contains("Buy bread", "1 of 2 completed", "Item completed.")
        .doesNotContain("Wash towels");
    assertThat(page(listPath + "?filter=completed", session))
        .contains("Wash towels", "1 of 2 completed")
        .doesNotContain("Buy bread");
    assertThat(page(listPath, session)).contains("Wash towels", "Buy bread", "1 of 2 completed");
    assertThat(page("/", session)).contains("Weekend chores", "1 of 2 completed");

    String editor = page(itemPath + "/edit?filter=completed", session);
    assertThat(editor).contains("Edit item", "value=\"Wash towels\"", "quick-add", "task-edit");
    mvc.perform(
            session
                .submit(itemPath + "/edit?filter=completed", editor)
                .param("title", "Fold towels"))
        .andExpect(status().isSeeOther())
        .andExpect(redirectedUrl(listPath + "?filter=completed"));
    assertThat(page(listPath + "?filter=completed", session))
        .contains("Fold towels", "Item updated.");

    mvc.perform(
            session
                .submit(itemPath + "/completion")
                .param("completed", "false")
                .param("filter", "completed"))
        .andExpect(status().isSeeOther())
        .andExpect(redirectedUrl(listPath + "?filter=completed"));
    assertThat(page(listPath + "?filter=completed", session))
        .contains("No completed items.", "0 of 2 completed", "Item reopened.");

    String confirmation = page(itemPath + "/delete?filter=open", session);
    assertThat(confirmation).contains("Delete item?", "Fold towels", "Confirm deletion");
    assertThat(page(listPath, session)).contains("Fold towels");
    mvc.perform(
            session
                .submit(itemPath + "/delete?filter=open", confirmation)
                .param("confirmed", "true"))
        .andExpect(status().isSeeOther())
        .andExpect(redirectedUrl(listPath + "?filter=open"));
    assertThat(page(listPath + "?filter=open", session))
        .contains("Item deleted.", "Buy bread", "0 of 1 completed")
        .doesNotContain("Fold towels");
    mvc.perform(get(itemPath + "/edit")).andExpect(status().isNotFound());

    String listConfirmation = page(listPath + "/delete", session);
    assertThat(listConfirmation)
        .contains("Delete list?", "Weekend chores", "also deletes all of its items");
    assertThat(page(listPath, session)).contains("Buy bread");
    mvc.perform(session.submit(listPath + "/delete", listConfirmation).param("confirmed", "true"))
        .andExpect(status().isSeeOther())
        .andExpect(redirectedUrl("/"));
    assertThat(page("/", session)).contains("List deleted.").doesNotContain("Weekend chores");
    mvc.perform(get(listPath)).andExpect(status().isNotFound());
  }

  @Test
  void rendersFieldErrorsAndKeepsExistingStateOnInvalidForms() throws Exception {
    var session = browser();
    mvc.perform(session.submit("/lists").param("name", "  "))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Enter a list name.")));

    String listPath = createdList(session, "Validation list");
    mvc.perform(
            session
                .submit(listPath + "/rename")
                .param("name", "n".repeat(TodoList.MAX_NAME_LENGTH + 1)))
        .andExpect(status().isUnprocessableContent())
        .andExpect(
            content().string(org.hamcrest.Matchers.containsString("Use at most 100 characters.")));
    mvc.perform(
            session
                .submit(listPath + "/items")
                .param("title", "t".repeat(TodoItem.MAX_TITLE_LENGTH + 1)))
        .andExpect(status().isUnprocessableContent())
        .andExpect(
            content().string(org.hamcrest.Matchers.containsString("Use at most 200 characters.")));
    assertThat(page(listPath, session)).contains("Validation list", "No items yet.");

    mvc.perform(session.submit(listPath + "/items").param("title", "Original title"))
        .andExpect(status().isSeeOther());
    String itemPath = extract(ITEM_PATH, page(listPath, session));
    mvc.perform(session.submit(itemPath + "/edit").param("title", "   "))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Enter an item title.")));
    assertThat(page(listPath, session)).contains("Original title", "0 of 1 completed");
  }

  @Test
  void rejectsNamesAndTitlesThatContainOnlyInvisibleCharacters() throws Exception {
    var session = browser();
    String invisible = "\u00a0\u200b\u202f";

    mvc.perform(session.submit("/lists").param("name", invisible))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Enter a list name.")));

    String listPath = createdList(session, "Visible list");
    mvc.perform(session.submit(listPath + "/items").param("title", invisible))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Enter an item title.")));
    assertThat(page(listPath, session)).contains("No items yet.", "0 of 0 completed");
  }

  @Test
  void returnsBadRequestForMalformedInputsAndRequiresDeleteConfirmation() throws Exception {
    var session = browser();
    var listId = todos.createList("Confirm changes");
    todos.addItem(listId, "Keep me");
    var itemId = todos.list(listId).items().getFirst().id();
    String listPath = "/lists/" + listId;
    String itemPath = listPath + "/items/" + itemId;

    mvc.perform(get("/lists/not-a-uuid")).andExpect(status().isBadRequest());
    mvc.perform(get(listPath).param("filter", "unknown")).andExpect(status().isBadRequest());
    assertThat(page(listPath + "/rename", session)).contains("rename-form", "Confirm changes");
    mvc.perform(get(itemPath + "/completion")).andExpect(status().isMethodNotAllowed());
    mvc.perform(session.submit(itemPath + "/completion").param("completed", "unknown"))
        .andExpect(status().isBadRequest());
    mvc.perform(session.submit(itemPath + "/delete").param("confirmed", "false"))
        .andExpect(status().isBadRequest());
    mvc.perform(session.submit(listPath + "/delete")).andExpect(status().isBadRequest());

    assertThat(todos.list(listId).item(itemId).completed()).isFalse();
  }

  @Test
  void returnsNotFoundForMissingListsAndItemsUnderTheWrongList() throws Exception {
    var session = browser();
    var ownerId = todos.createList("Owner list");
    var otherId = todos.createList("Other list");
    todos.addItem(ownerId, "Owned item");
    var itemId = todos.list(ownerId).items().getFirst().id();
    String wrongItemPath = "/lists/" + otherId + "/items/" + itemId;
    String missingListPath = "/lists/" + UUID.randomUUID();

    mvc.perform(get(missingListPath)).andExpect(status().isNotFound());
    mvc.perform(session.submit(missingListPath + "/rename").param("name", "Missing"))
        .andExpect(status().isNotFound());
    mvc.perform(get(wrongItemPath + "/edit")).andExpect(status().isNotFound());
    mvc.perform(get(wrongItemPath + "/delete")).andExpect(status().isNotFound());
    mvc.perform(session.submit(wrongItemPath + "/edit").param("title", "Changed"))
        .andExpect(status().isNotFound());
    mvc.perform(session.submit(wrongItemPath + "/completion").param("completed", "true"))
        .andExpect(status().isNotFound());
    mvc.perform(session.submit(wrongItemPath + "/delete").param("confirmed", "true"))
        .andExpect(status().isNotFound());

    assertThat(todos.list(ownerId).item(itemId).title()).isEqualTo("Owned item");
    assertThat(todos.list(ownerId).item(itemId).completed()).isFalse();
    assertThat(todos.list(otherId).items()).isEmpty();
  }

  @Test
  void requiresCsrfTokensFromTheSameSessionWithoutALoginFlow() throws Exception {
    var session = browser();
    var other = browser();

    mvc.perform(get("/login")).andExpect(status().isNotFound());
    mvc.perform(post("/lists").session(session.session()).param("name", "No token"))
        .andExpect(status().isForbidden());
    mvc.perform(
            post("/lists")
                .session(other.session())
                .param("_csrf", session.token())
                .param("name", "Wrong session"))
        .andExpect(status().isForbidden());
    assertThat(page("/", session)).doesNotContain("No token", "Wrong session");
  }

  @Test
  void escapesUserProvidedTextInRenderedViews() throws Exception {
    var session = browser();
    String listPath = createdList(session, "<script>alert(1)</script>");
    mvc.perform(session.submit(listPath + "/items").param("title", "<b>Markup</b>"))
        .andExpect(status().isSeeOther());

    assertThat(page(listPath, session))
        .contains("&lt;script&gt;alert(1)&lt;/script&gt;", "&lt;b&gt;Markup&lt;/b&gt;")
        .doesNotContain("<script>", "<b>Markup</b>");
  }

  @Test
  void enhancedValidationKeepsTheCurrentUrlAndRendersTheInlineEditor() throws Exception {
    var session = browser();
    var listId = todos.createList("Inline editing");
    todos.addItem(listId, "Original title");
    var itemId = todos.list(listId).items().getFirst().id();
    String editPath = "/lists/" + listId + "/items/" + itemId + "/edit";

    String html =
        mvc.perform(session.submit(editPath).header("HX-Request", "true").param("title", " "))
            .andExpect(status().isUnprocessableContent())
            .andExpect(header().string("HX-Push-Url", "false"))
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(html).contains("task-edit", "aria-invalid=\"true\"", "Enter an item title.");
    assertThat(todos.list(listId).item(itemId).title()).isEqualTo("Original title");
  }

  private BrowserSession browser() throws Exception {
    var result = mvc.perform(get("/")).andExpect(status().isOk()).andReturn();
    String token = extract(CSRF_TOKEN, result.getResponse().getContentAsString());
    return new BrowserSession((MockHttpSession) result.getRequest().getSession(false), token);
  }

  private String page(String path, BrowserSession browser) throws Exception {
    return mvc.perform(get(path).session(browser.session()))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private String createdList(BrowserSession browser, String name) throws Exception {
    String path =
        mvc.perform(browser.submit("/lists").param("name", name))
            .andExpect(status().isSeeOther())
            .andReturn()
            .getResponse()
            .getRedirectedUrl();
    assertThat(path).matches("/lists/[a-f0-9-]+");
    return path;
  }

  private static String extract(Pattern pattern, String html) {
    var match = pattern.matcher(html);
    assertThat(match.find()).as("page contains %s", pattern).isTrue();
    return match.group(1);
  }

  private record BrowserSession(MockHttpSession session, String token) {

    MockHttpServletRequestBuilder submit(String path) {
      return post(path).session(session).param("_csrf", token);
    }

    MockHttpServletRequestBuilder submit(String path, String formPage) {
      return post(path).session(session).param("_csrf", extract(CSRF_TOKEN, formPage));
    }
  }
}
