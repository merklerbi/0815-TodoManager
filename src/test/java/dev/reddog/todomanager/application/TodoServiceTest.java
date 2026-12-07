package dev.reddog.todomanager.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.reddog.todomanager.domain.TodoItem;
import dev.reddog.todomanager.domain.TodoList;
import dev.reddog.todomanager.domain.TodoNotFoundException;
import dev.reddog.todomanager.infrastructure.InMemoryTodoListRepository;
import org.junit.jupiter.api.Test;

class TodoServiceTest {

  private final TodoService todos = new TodoService(new InMemoryTodoListRepository());

  @Test
  void managesListsAndItemsThroughTheRepository() {
    var groceries = todos.createList("Groceries");
    var chores = todos.createList("Chores");
    todos.renameList(groceries, "Shopping");
    todos.addItem(groceries, "Apples");
    var itemId = todos.list(groceries).items().getFirst().id();
    todos.editItem(groceries, itemId, "Pears");
    todos.setItemCompleted(groceries, itemId, true);

    assertThat(todos.lists()).extracting(TodoList::name).containsExactly("Shopping", "Chores");
    assertThat(todos.list(groceries).items()).extracting(TodoItem::title).containsExactly("Pears");
    assertThat(todos.list(groceries).completedCount()).isEqualTo(1);
    assertThat(todos.list(chores).items()).isEmpty();

    todos.deleteItem(groceries, itemId);
    assertThat(todos.list(groceries).items()).isEmpty();

    todos.addItem(groceries, "Oranges");
    todos.deleteList(groceries);
    assertThat(todos.lists()).extracting(TodoList::id).containsExactly(chores);
    assertThatThrownBy(() -> todos.list(groceries)).isInstanceOf(TodoNotFoundException.class);
    assertThatThrownBy(() -> todos.addItem(groceries, "Late"))
        .isInstanceOf(TodoNotFoundException.class);
  }

  @Test
  void rejectsMutationsAgainstWrongListWithoutChangingEitherList() {
    var first = todos.createList("First");
    var second = todos.createList("Second");
    todos.addItem(first, "Keep me");
    var itemId = todos.list(first).items().getFirst().id();

    assertThatThrownBy(() -> todos.editItem(second, itemId, "Changed"))
        .isInstanceOf(TodoNotFoundException.class);
    assertThatThrownBy(() -> todos.setItemCompleted(second, itemId, true))
        .isInstanceOf(TodoNotFoundException.class);
    assertThatThrownBy(() -> todos.deleteItem(second, itemId))
        .isInstanceOf(TodoNotFoundException.class);
    assertThat(todos.list(first).item(itemId).title()).isEqualTo("Keep me");
    assertThat(todos.list(first).item(itemId).completed()).isFalse();
    assertThat(todos.list(second).items()).isEmpty();
  }
}
