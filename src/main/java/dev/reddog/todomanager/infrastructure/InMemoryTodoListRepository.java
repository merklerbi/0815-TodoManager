package dev.reddog.todomanager.infrastructure;

import dev.reddog.todomanager.domain.TodoList;
import dev.reddog.todomanager.domain.TodoListRepository;
import dev.reddog.todomanager.domain.TodoNotFoundException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryTodoListRepository implements TodoListRepository {

  private final Map<UUID, TodoList> lists = new LinkedHashMap<>();

  @Override
  public synchronized List<TodoList> findAll() {
    return List.copyOf(lists.values());
  }

  @Override
  public synchronized Optional<TodoList> findById(UUID listId) {
    return Optional.ofNullable(lists.get(listId));
  }

  @Override
  public synchronized void add(TodoList list) {
    if (lists.putIfAbsent(list.id(), list) != null) {
      throw new IllegalArgumentException("A list with this identifier already exists.");
    }
  }

  @Override
  public synchronized void update(UUID listId, UnaryOperator<TodoList> change) {
    TodoList current = findById(listId).orElseThrow(TodoNotFoundException::list);
    TodoList updated = change.apply(current);
    if (!listId.equals(updated.id())) {
      throw new IllegalArgumentException("A change must preserve the list identifier.");
    }
    lists.put(listId, updated);
  }

  @Override
  public synchronized void delete(UUID listId) {
    if (lists.remove(listId) == null) {
      throw TodoNotFoundException.list();
    }
  }
}
