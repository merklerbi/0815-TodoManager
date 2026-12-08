package dev.reddog.todomanager.presentation;

import dev.reddog.todomanager.domain.TodoItem;
import dev.reddog.todomanager.domain.TodoText;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record ItemForm(
    @NotBlank(message = "Enter an item title.")
        @Size(max = TodoItem.MAX_TITLE_LENGTH, message = "Use at most {max} characters.")
        String title) {

  ItemForm {
    title = TodoText.normalize(title);
  }
}
