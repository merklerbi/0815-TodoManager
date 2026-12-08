package dev.reddog.todomanager.domain;

public final class TodoText {

  private TodoText() {}

  public static String normalize(String text) {
    if (text == null) {
      return null;
    }
    String stripped = text.strip();
    return stripped.codePoints().anyMatch(TodoText::hasContent) ? stripped : "";
  }

  static String required(String text, int maxLength) {
    String normalized = normalize(text);
    if (normalized == null || normalized.isEmpty()) {
      throw new IllegalArgumentException("Todo names and titles must contain text.");
    }
    if (normalized.length() > maxLength) {
      throw new IllegalArgumentException("Text must be at most " + maxLength + " characters.");
    }
    return normalized;
  }

  private static boolean hasContent(int codePoint) {
    return switch (Character.getType(codePoint)) {
      case Character.SPACE_SEPARATOR,
          Character.LINE_SEPARATOR,
          Character.PARAGRAPH_SEPARATOR,
          Character.CONTROL,
          Character.FORMAT ->
          false;
      default -> true;
    };
  }
}
