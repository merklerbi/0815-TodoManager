package dev.reddog.todomanager.presentation;

import dev.reddog.todomanager.application.TodoService;
import dev.reddog.todomanager.domain.TodoList;
import dev.reddog.todomanager.domain.TodoNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

@Controller
class TodoController {

  private final TodoService todos;

  TodoController(TodoService todos) {
    this.todos = todos;
  }

  @ModelAttribute
  void prepareCsrfToken(@RequestAttribute("_csrf") CsrfToken token) {
    // Resolve the session token before Thymeleaf writes the sidebar and page content.
    token.getToken();
  }

  @GetMapping("/")
  ModelAndView home() {
    return homePage().addObject("listForm", new ListForm(""));
  }

  @PostMapping("/lists")
  ModelAndView createList(
      @Valid @ModelAttribute("listForm") ListForm form,
      BindingResult errors,
      RedirectAttributes redirect,
      HttpServletResponse response) {
    if (errors.hasErrors()) {
      return invalid(homePage(), response);
    }
    UUID listId = todos.createList(form.name());
    return redirect(listPath(listId, ItemFilter.ALL), "List created.", redirect);
  }

  @GetMapping("/lists/{listId}")
  ModelAndView showList(
      @PathVariable UUID listId, @RequestParam(defaultValue = "all") ItemFilter filter) {
    var workspace = openList(listId);
    return listPage(workspace, filter, null).addObject("itemForm", new ItemForm(""));
  }

  @GetMapping("/lists/{listId}/rename")
  ModelAndView renameListForm(
      @PathVariable UUID listId, @RequestParam(defaultValue = "all") ItemFilter filter) {
    var workspace = openList(listId);
    return listPage(workspace, filter, null)
        .addObject("renaming", true)
        .addObject("listForm", new ListForm(workspace.selected().name()))
        .addObject("itemForm", new ItemForm(""));
  }

  @PostMapping("/lists/{listId}/rename")
  ModelAndView renameList(
      @PathVariable UUID listId,
      @RequestParam(defaultValue = "all") ItemFilter filter,
      @Valid @ModelAttribute("listForm") ListForm form,
      BindingResult errors,
      RedirectAttributes redirect,
      HttpServletResponse response) {
    if (errors.hasErrors()) {
      return invalid(listPage(openList(listId), filter, null), response)
          .addObject("itemForm", new ItemForm(""))
          .addObject("renaming", true);
    }
    todos.renameList(listId, form.name());
    return redirect(listPath(listId, filter), "List renamed.", redirect);
  }

  @GetMapping("/lists/{listId}/delete")
  ModelAndView confirmListDeletion(
      @PathVariable UUID listId, @RequestParam(defaultValue = "all") ItemFilter filter) {
    var workspace = openList(listId);
    return confirmationPage(
        workspace,
        "Delete list?",
        workspace.selected().name(),
        "Deleting this list also deletes all of its items.",
        "/lists/" + listId + "/delete",
        listPath(listId, filter));
  }

  @PostMapping(path = "/lists/{listId}/delete", params = "confirmed=true")
  ModelAndView deleteList(@PathVariable UUID listId, RedirectAttributes redirect) {
    todos.deleteList(listId);
    return redirect("/", "List deleted.", redirect);
  }

  @PostMapping("/lists/{listId}/items")
  ModelAndView addItem(
      @PathVariable UUID listId,
      @RequestParam(defaultValue = "all") ItemFilter filter,
      @Valid @ModelAttribute("itemForm") ItemForm form,
      BindingResult errors,
      RedirectAttributes redirect,
      HttpServletResponse response) {
    if (errors.hasErrors()) {
      return invalid(listPage(openList(listId), filter, null), response);
    }
    todos.addItem(listId, form.title());
    return redirect(listPath(listId, filter), "Item added.", redirect);
  }

  @GetMapping("/lists/{listId}/items/{itemId}/edit")
  ModelAndView editItemForm(
      @PathVariable UUID listId,
      @PathVariable UUID itemId,
      @RequestParam(defaultValue = "all") ItemFilter filter) {
    var workspace = openList(listId);
    var item = workspace.selected().item(itemId);
    return listPage(workspace, filter, itemId)
        .addObject("itemForm", new ItemForm(""))
        .addObject("editForm", new ItemForm(item.title()));
  }

  @PostMapping("/lists/{listId}/items/{itemId}/edit")
  ModelAndView editItem(
      @PathVariable UUID listId,
      @PathVariable UUID itemId,
      @RequestParam(defaultValue = "all") ItemFilter filter,
      @Valid @ModelAttribute("editForm") ItemForm form,
      BindingResult errors,
      RedirectAttributes redirect,
      HttpServletResponse response) {
    if (errors.hasErrors()) {
      var workspace = openList(listId);
      workspace.selected().item(itemId);
      return invalid(listPage(workspace, filter, itemId), response)
          .addObject("itemForm", new ItemForm(""));
    }
    todos.editItem(listId, itemId, form.title());
    return redirect(listPath(listId, filter), "Item updated.", redirect);
  }

  @PostMapping("/lists/{listId}/items/{itemId}/completion")
  ModelAndView setItemCompletion(
      @PathVariable UUID listId,
      @PathVariable UUID itemId,
      @RequestParam(defaultValue = "all") ItemFilter filter,
      @RequestParam boolean completed,
      RedirectAttributes redirect) {
    todos.setItemCompleted(listId, itemId, completed);
    return redirect(
        listPath(listId, filter), completed ? "Item completed." : "Item reopened.", redirect);
  }

  @GetMapping("/lists/{listId}/items/{itemId}/delete")
  ModelAndView confirmItemDeletion(
      @PathVariable UUID listId,
      @PathVariable UUID itemId,
      @RequestParam(defaultValue = "all") ItemFilter filter) {
    var workspace = openList(listId);
    var item = workspace.selected().item(itemId);
    return confirmationPage(
        workspace,
        "Delete item?",
        item.title(),
        "This item will be permanently deleted.",
        withFilter("/lists/" + listId + "/items/" + itemId + "/delete", filter),
        listPath(listId, filter));
  }

  @PostMapping(path = "/lists/{listId}/items/{itemId}/delete", params = "confirmed=true")
  ModelAndView deleteItem(
      @PathVariable UUID listId,
      @PathVariable UUID itemId,
      @RequestParam(defaultValue = "all") ItemFilter filter,
      RedirectAttributes redirect) {
    todos.deleteItem(listId, itemId);
    return redirect(listPath(listId, filter), "Item deleted.", redirect);
  }

  private ModelAndView homePage() {
    return workspacePage("home", todos.lists(), null);
  }

  private static ModelAndView listPage(OpenList workspace, ItemFilter filter, UUID editedItemId) {
    var list = workspace.selected();
    return workspacePage("list", workspace.lists(), list.id())
        .addObject("list", TodoListView.from(list, filter, editedItemId))
        .addObject("editedItemId", editedItemId)
        .addObject("listPath", listPath(list.id(), filter))
        .addObject("filter", filter.query());
  }

  private OpenList openList(UUID listId) {
    var lists = todos.lists();
    var selected =
        lists.stream()
            .filter(list -> list.id().equals(listId))
            .findFirst()
            .orElseThrow(TodoNotFoundException::list);
    return new OpenList(lists, selected);
  }

  private static ModelAndView workspacePage(String view, List<TodoList> lists, UUID selectedId) {
    return new ModelAndView(view)
        .addObject("lists", lists.stream().map(TodoListView.Summary::from).toList())
        .addObject("selectedId", selectedId);
  }

  private static ModelAndView invalid(ModelAndView page, HttpServletResponse response) {
    response.setHeader("HX-Push-Url", "false");
    page.setStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    return page;
  }

  private static ModelAndView confirmationPage(
      OpenList workspace,
      String heading,
      String name,
      String message,
      String action,
      String cancel) {
    return workspacePage("confirm-delete", workspace.lists(), workspace.selected().id())
        .addObject("selectedName", workspace.selected().name())
        .addObject("heading", heading)
        .addObject("name", name)
        .addObject("message", message)
        .addObject("action", action)
        .addObject("cancel", cancel);
  }

  private static ModelAndView redirect(String path, String message, RedirectAttributes attributes) {
    attributes.addFlashAttribute("notice", message);
    var view = new RedirectView(path, true);
    view.setStatusCode(HttpStatus.SEE_OTHER);
    view.setExposeModelAttributes(false);
    return new ModelAndView(view);
  }

  private static String listPath(UUID listId, ItemFilter filter) {
    return withFilter("/lists/" + listId, filter);
  }

  private static String withFilter(String path, ItemFilter filter) {
    return filter == ItemFilter.ALL ? path : path + "?filter=" + filter.query();
  }

  private record OpenList(List<TodoList> lists, TodoList selected) {}
}
