package dev.reddog.todomanager.presentation;

import dev.reddog.todomanager.domain.TodoList;
import dev.reddog.todomanager.domain.TodoText;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record ListForm(
    @NotBlank(message = "Enter a list name.")
        @Size(max = TodoList.MAX_NAME_LENGTH, message = "Use at most {max} characters.")
        String name) {

  ListForm {
    name = TodoText.normalize(name);
  }
}
