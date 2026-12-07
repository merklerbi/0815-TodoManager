package dev.reddog.todomanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TodoManagerApplication {

  public static void main(String[] args) {
    SpringApplication.run(TodoManagerApplication.class, args);
  }
}
