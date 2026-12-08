package dev.reddog.todomanager.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TodoListTest {

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  ", "\u2003\t\n", "\u00a0", "\u200b\u202f"})
  void rejectsBlankNamesAndTitles(String blank) {
    var list = new TodoList("Tasks").addItem("First");
    UUID itemId = list.items().getFirst().id();

    assertThatThrownBy(() -> new TodoList(blank)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> list.rename(blank)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> list.addItem(blank)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> list.editItem(itemId, blank))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void trimsTextAndEnforcesLengthLimitsOnCreationAndEditing() {
    String name = "n".repeat(TodoList.MAX_NAME_LENGTH);
    String title = "t".repeat(TodoItem.MAX_TITLE_LENGTH);
    var list = new TodoList(" " + name + " ").addItem(" " + title + " ");
    var item = list.items().getFirst();

    assertThat(list.name()).isEqualTo(name);
    assertThat(item.title()).isEqualTo(title);
    assertThatThrownBy(() -> new TodoList(name + "n")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> list.rename(name + "n")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> list.addItem(title + "t"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> list.editItem(item.id(), title + "t"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void preservesIdentityAndComputesProgressAcrossItemTransitions() {
    var initial = new TodoList("Tasks").addItem("First").addItem("Second");
    UUID firstId = initial.items().getFirst().id();

    var completed = initial.setItemCompleted(firstId, true).setItemCompleted(firstId, true);
    var edited = completed.rename("Today").editItem(firstId, "Edited");
    var reopened = edited.setItemCompleted(firstId, false);

    assertThat(initial.completedCount()).isZero();
    assertThat(initial.item(firstId).title()).isEqualTo("First");
    assertThat(edited.id()).isEqualTo(initial.id());
    assertThat(edited.item(firstId).id()).isEqualTo(firstId);
    assertThat(edited.item(firstId).title()).isEqualTo("Edited");
    assertThat(edited.item(firstId).completed()).isTrue();
    assertThat(edited.completedCount()).isEqualTo(1);
    assertThat(edited.removeItem(firstId).completedCount()).isZero();
    assertThat(reopened.item(firstId).completed()).isFalse();
    assertThat(reopened.completedCount()).isZero();
    assertThat(reopened.removeItem(firstId).items())
        .extracting(TodoItem::title)
        .containsExactly("Second");
    assertThatThrownBy(() -> reopened.items().clear())
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void rejectsOperationsOnAnItemFromAnotherList() {
    UUID foreignId = new TodoList("Other").addItem("Foreign").items().getFirst().id();
    var list = new TodoList("Tasks").addItem("Mine");

    assertThatThrownBy(() -> list.item(foreignId)).isInstanceOf(TodoNotFoundException.class);
    assertThatThrownBy(() -> list.editItem(foreignId, "Edited"))
        .isInstanceOf(TodoNotFoundException.class);
    assertThatThrownBy(() -> list.setItemCompleted(foreignId, true))
        .isInstanceOf(TodoNotFoundException.class);
    assertThatThrownBy(() -> list.removeItem(foreignId)).isInstanceOf(TodoNotFoundException.class);
  }
}
