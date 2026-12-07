package dev.reddog.todomanager.domain;

public final class TodoNotFoundException extends RuntimeException {

  private TodoNotFoundException(String message) {
    super(message);
  }

  public static TodoNotFoundException list() {
    return new TodoNotFoundException("This todo list could not be found.");
  }

  static TodoNotFoundException item() {
    return new TodoNotFoundException("This todo item could not be found in the list.");
  }
}
