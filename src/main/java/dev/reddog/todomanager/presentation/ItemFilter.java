package dev.reddog.todomanager.presentation;

import dev.reddog.todomanager.domain.TodoItem;
import java.util.Locale;

enum ItemFilter {
  ALL,
  OPEN,
  COMPLETED;

  String query() {
    return name().toLowerCase(Locale.ROOT);
  }

  boolean includes(TodoItem item) {
    return switch (this) {
      case ALL -> true;
      case OPEN -> !item.completed();
      case COMPLETED -> item.completed();
    };
  }
}
