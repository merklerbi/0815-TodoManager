package dev.reddog.todomanager.domain;

import java.util.UUID;

public final class TodoItem {

  public static final int MAX_TITLE_LENGTH = 200;

  private final UUID id;
  private final String title;
  private final boolean completed;

  TodoItem(String title) {
    this(UUID.randomUUID(), title, false);
  }

  private TodoItem(UUID id, String title, boolean completed) {
    this.id = id;
    this.title = TodoText.required(title, MAX_TITLE_LENGTH);
    this.completed = completed;
  }

  public UUID id() {
    return id;
  }

  public String title() {
    return title;
  }

  public boolean completed() {
    return completed;
  }

  TodoItem edit(String title) {
    return new TodoItem(id, title, completed);
  }

  TodoItem setCompleted(boolean completed) {
    return new TodoItem(id, title, completed);
  }
}
