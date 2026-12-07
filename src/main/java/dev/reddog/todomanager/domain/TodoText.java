package dev.reddog.todomanager.domain;

final class TodoText {

  private TodoText() {}

  static String required(String text, int maxLength) {
    if (text == null || text.isBlank()) {
      throw new IllegalArgumentException("Todo names and titles must contain text.");
    }
    String stripped = text.strip();
    if (stripped.length() > maxLength) {
      throw new IllegalArgumentException("Text must be at most " + maxLength + " characters.");
    }
    return stripped;
  }
}
