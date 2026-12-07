package dev.reddog.todomanager.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

public final class TodoList {

  public static final int MAX_NAME_LENGTH = 100;

  private final UUID id;
  private final String name;
  private final List<TodoItem> items;

  public TodoList(String name) {
    this(UUID.randomUUID(), name, List.of());
  }

  private TodoList(UUID id, String name, List<TodoItem> items) {
    this.id = id;
    this.name = TodoText.required(name, MAX_NAME_LENGTH);
    this.items = List.copyOf(items);
  }

  public UUID id() {
    return id;
  }

  public String name() {
    return name;
  }

  public List<TodoItem> items() {
    return items;
  }

  public TodoItem item(UUID itemId) {
    return items.get(itemIndex(itemId));
  }

  public int completedCount() {
    return (int) items.stream().filter(TodoItem::completed).count();
  }

  public TodoList rename(String name) {
    return new TodoList(id, name, items);
  }

  public TodoList addItem(String title) {
    var changed = new ArrayList<>(items);
    changed.add(new TodoItem(title));
    return new TodoList(id, name, changed);
  }

  public TodoList editItem(UUID itemId, String title) {
    return updateItem(itemId, item -> item.edit(title));
  }

  public TodoList setItemCompleted(UUID itemId, boolean completed) {
    return updateItem(itemId, item -> item.setCompleted(completed));
  }

  public TodoList removeItem(UUID itemId) {
    int index = itemIndex(itemId);
    var changed = new ArrayList<>(items);
    changed.remove(index);
    return new TodoList(id, name, changed);
  }

  private TodoList updateItem(UUID itemId, UnaryOperator<TodoItem> update) {
    int index = itemIndex(itemId);
    var changed = new ArrayList<>(items);
    changed.set(index, update.apply(items.get(index)));
    return new TodoList(id, name, changed);
  }

  private int itemIndex(UUID itemId) {
    for (int index = 0; index < items.size(); index++) {
      if (items.get(index).id().equals(itemId)) {
        return index;
      }
    }
    throw TodoNotFoundException.item();
  }
}
