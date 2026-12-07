package dev.reddog.todomanager.presentation;

import dev.reddog.todomanager.application.TodoService;
import dev.reddog.todomanager.domain.TodoList;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

  @GetMapping("/")
  ModelAndView home() {
    return homePage(HttpStatus.OK).addObject("listForm", new ListForm(""));
  }

  @PostMapping("/lists")
  ModelAndView createList(
      @Valid @ModelAttribute("listForm") ListForm form,
      BindingResult errors,
      RedirectAttributes redirect) {
    if (errors.hasErrors()) {
      return homePage(HttpStatus.UNPROCESSABLE_CONTENT);
    }
    UUID listId = todos.createList(form.name());
    return redirect(listPath(listId, ItemFilter.ALL), "List created.", redirect);
  }

  @GetMapping("/lists/{listId}")
  ModelAndView showList(
      @PathVariable UUID listId, @RequestParam(defaultValue = "all") ItemFilter filter) {
    TodoList list = todos.list(listId);
    return listPage(list, filter, HttpStatus.OK)
        .addObject("listForm", new ListForm(list.name()))
        .addObject("itemForm", new ItemForm(""));
  }

  @PostMapping("/lists/{listId}/rename")
  ModelAndView renameList(
      @PathVariable UUID listId,
      @RequestParam(defaultValue = "all") ItemFilter filter,
      @Valid @ModelAttribute("listForm") ListForm form,
      BindingResult errors,
      RedirectAttributes redirect) {
    if (errors.hasErrors()) {
      return listPage(todos.list(listId), filter, HttpStatus.UNPROCESSABLE_CONTENT)
          .addObject("itemForm", new ItemForm(""));
    }
    todos.renameList(listId, form.name());
    return redirect(listPath(listId, filter), "List renamed.", redirect);
  }

  @GetMapping("/lists/{listId}/delete")
  ModelAndView confirmListDeletion(
      @PathVariable UUID listId, @RequestParam(defaultValue = "all") ItemFilter filter) {
    TodoList list = todos.list(listId);
    return confirmationPage(
        "Delete list?",
        list.name(),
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
      RedirectAttributes redirect) {
    if (errors.hasErrors()) {
      TodoList list = todos.list(listId);
      return listPage(list, filter, HttpStatus.UNPROCESSABLE_CONTENT)
          .addObject("listForm", new ListForm(list.name()));
    }
    todos.addItem(listId, form.title());
    return redirect(listPath(listId, filter), "Item added.", redirect);
  }

  @GetMapping("/lists/{listId}/items/{itemId}/edit")
  ModelAndView editItemForm(
      @PathVariable UUID listId,
      @PathVariable UUID itemId,
      @RequestParam(defaultValue = "all") ItemFilter filter) {
    var item = todos.list(listId).item(itemId);
    return itemEditor(listId, itemId, filter, HttpStatus.OK)
        .addObject("itemForm", new ItemForm(item.title()));
  }

  @PostMapping("/lists/{listId}/items/{itemId}/edit")
  ModelAndView editItem(
      @PathVariable UUID listId,
      @PathVariable UUID itemId,
      @RequestParam(defaultValue = "all") ItemFilter filter,
      @Valid @ModelAttribute("itemForm") ItemForm form,
      BindingResult errors,
      RedirectAttributes redirect) {
    if (errors.hasErrors()) {
      todos.list(listId).item(itemId);
      return itemEditor(listId, itemId, filter, HttpStatus.UNPROCESSABLE_CONTENT);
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
    var item = todos.list(listId).item(itemId);
    return confirmationPage(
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

  private ModelAndView homePage(HttpStatus status) {
    return new ModelAndView("home", status)
        .addObject("lists", todos.lists().stream().map(TodoListView.Summary::from).toList());
  }

  private static ModelAndView listPage(TodoList list, ItemFilter filter, HttpStatus status) {
    return new ModelAndView("list", status)
        .addObject("list", TodoListView.from(list, filter))
        .addObject("filter", filter.query());
  }

  private static ModelAndView itemEditor(
      UUID listId, UUID itemId, ItemFilter filter, HttpStatus status) {
    return new ModelAndView("item-edit", status)
        .addObject("action", withFilter("/lists/" + listId + "/items/" + itemId + "/edit", filter))
        .addObject("cancel", listPath(listId, filter));
  }

  private static ModelAndView confirmationPage(
      String heading, String name, String message, String action, String cancel) {
    return new ModelAndView("confirm-delete")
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
}
