package dev.reddog.todomanager.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

public interface TodoListRepository {

  List<TodoList> findAll();

  Optional<TodoList> findById(UUID listId);

  void add(TodoList list);

  /** Applies a change atomically to the current list. Fails if the list has been deleted. */
  void update(UUID listId, UnaryOperator<TodoList> change);

  void delete(UUID listId);
}
