package dev.reddog.todomanager.presentation;

import dev.reddog.todomanager.domain.TodoItem;
import dev.reddog.todomanager.domain.TodoList;
import java.util.List;
import java.util.UUID;

record TodoListView(Summary summary, List<Item> items) {

  static TodoListView from(TodoList list, ItemFilter filter, UUID editedItemId) {
    var items =
        list.items().stream()
            .filter(item -> filter.includes(item) || item.id().equals(editedItemId))
            .map(Item::from)
            .toList();
    return new TodoListView(Summary.from(list), items);
  }

  record Summary(UUID id, String name, int completedCount, int itemCount) {

    static Summary from(TodoList list) {
      return new Summary(list.id(), list.name(), list.completedCount(), list.items().size());
    }

    public int openCount() {
      return itemCount - completedCount;
    }
  }

  record Item(UUID id, String title, boolean completed) {

    static Item from(TodoItem item) {
      return new Item(item.id(), item.title(), item.completed());
    }
  }
}
