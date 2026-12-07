package dev.reddog.todomanager.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.reddog.todomanager.domain.TodoItem;
import dev.reddog.todomanager.domain.TodoList;
import dev.reddog.todomanager.domain.TodoNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class InMemoryTodoListRepositoryTest {

  private final InMemoryTodoListRepository repository = new InMemoryTodoListRepository();

  @Test
  void readsImmutableSnapshotsInCreationOrder() {
    var first = new TodoList("First");
    var second = new TodoList("Second");
    repository.add(first);
    repository.add(second);
    List<TodoList> before = repository.findAll();

    repository.update(first.id(), list -> list.rename("Renamed"));

    assertThat(before).extracting(TodoList::name).containsExactly("First", "Second");
    assertThat(repository.findAll())
        .extracting(TodoList::name)
        .containsExactly("Renamed", "Second");
    assertThatThrownBy(before::clear).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> repository.add(first)).isInstanceOf(IllegalArgumentException.class);
    assertThat(repository.findById(first.id()))
        .get()
        .extracting(TodoList::name)
        .isEqualTo("Renamed");
  }

  @Test
  void failedChangesPreserveStateAndDeletedListsCannotBeUpdated() {
    var list = new TodoList("Tasks");
    repository.add(list);

    assertThatThrownBy(() -> repository.update(list.id(), current -> current.rename(" ")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> repository.update(list.id(), current -> new TodoList("Different")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(repository.findById(list.id())).containsSame(list);

    repository.delete(list.id());

    assertThatThrownBy(() -> repository.update(list.id(), current -> current.addItem("Late")))
        .isInstanceOf(TodoNotFoundException.class);
    assertThatThrownBy(() -> repository.delete(list.id()))
        .isInstanceOf(TodoNotFoundException.class);
    assertThat(repository.findById(list.id())).isEmpty();
  }

  @Test
  void concurrentChangesUseTheLatestAggregateWithoutLosingWrites() throws Exception {
    var list = new TodoList("Tasks").addItem("Original");
    var itemId = list.items().getFirst().id();
    repository.add(list);
    var start = new CyclicBarrier(3);

    try (var executor = Executors.newFixedThreadPool(3)) {
      Future<Void> edit =
          executor.submit(() -> {
            start.await(5, TimeUnit.SECONDS);
            repository.update(list.id(), current -> current.editItem(itemId, "Edited"));
            return null;
          });
      Future<Void> complete =
          executor.submit(() -> {
            start.await(5, TimeUnit.SECONDS);
            repository.update(list.id(), current -> current.setItemCompleted(itemId, true));
            return null;
          });
      Future<Void> add =
          executor.submit(() -> {
            start.await(5, TimeUnit.SECONDS);
            repository.update(list.id(), current -> current.addItem("Added"));
            return null;
          });
      for (Future<Void> change : List.of(edit, complete, add)) {
        change.get(5, TimeUnit.SECONDS);
      }
    }

    TodoList result = repository.findById(list.id()).orElseThrow();
    assertThat(result.item(itemId).completed()).isTrue();
    assertThat(result.items()).extracting(TodoItem::title).containsExactly("Edited", "Added");
  }

  @Test
  void concurrentAddsKeepEveryItem() throws Exception {
    var list = new TodoList("Tasks");
    repository.add(list);
    int workers = 4;
    int addsPerWorker = 25;
    var start = new CyclicBarrier(workers);
    var futures = new ArrayList<Future<Void>>();

    try (var executor = Executors.newFixedThreadPool(workers)) {
      for (int worker = 0; worker < workers; worker++) {
        int workerId = worker;
        futures.add(
            executor.submit(() -> {
              start.await(5, TimeUnit.SECONDS);
              for (int number = 0; number < addsPerWorker; number++) {
                String title = "Item " + workerId + "-" + number;
                repository.update(list.id(), current -> current.addItem(title));
              }
              return null;
            }));
      }
      for (Future<Void> write : futures) {
        write.get(5, TimeUnit.SECONDS);
      }
    }

    assertThat(repository.findById(list.id()).orElseThrow().items())
        .extracting(TodoItem::title)
        .hasSize(workers * addsPerWorker)
        .doesNotHaveDuplicates();
  }
}
