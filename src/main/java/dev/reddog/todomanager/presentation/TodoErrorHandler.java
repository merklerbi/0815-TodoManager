package dev.reddog.todomanager.presentation;

import dev.reddog.todomanager.domain.TodoNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
class TodoErrorHandler {

  @ExceptionHandler(TodoNotFoundException.class)
  ModelAndView notFound(TodoNotFoundException exception) {
    return new ModelAndView("error", HttpStatus.NOT_FOUND)
        .addObject("status", HttpStatus.NOT_FOUND.value())
        .addObject("detail", exception.getMessage());
  }
}
