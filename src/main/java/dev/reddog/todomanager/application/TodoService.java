package dev.reddog.todomanager.application;

import dev.reddog.todomanager.domain.TodoList;
import dev.reddog.todomanager.domain.TodoListRepository;
import dev.reddog.todomanager.domain.TodoNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TodoService {

  private final TodoListRepository repository;

  public TodoService(TodoListRepository repository) {
    this.repository = repository;
  }

  public List<TodoList> lists() {
    return repository.findAll();
  }

  public TodoList list(UUID listId) {
    return repository.findById(listId).orElseThrow(TodoNotFoundException::list);
  }

  public UUID createList(String name) {
    var list = new TodoList(name);
    repository.add(list);
    return list.id();
  }

  public void renameList(UUID listId, String name) {
    repository.update(listId, list -> list.rename(name));
  }

  public void deleteList(UUID listId) {
    repository.delete(listId);
  }

  public void addItem(UUID listId, String title) {
    repository.update(listId, list -> list.addItem(title));
  }

  public void editItem(UUID listId, UUID itemId, String title) {
    repository.update(listId, list -> list.editItem(itemId, title));
  }

  public void setItemCompleted(UUID listId, UUID itemId, boolean completed) {
    repository.update(listId, list -> list.setItemCompleted(itemId, completed));
  }

  public void deleteItem(UUID listId, UUID itemId) {
    repository.update(listId, list -> list.removeItem(itemId));
  }
}
