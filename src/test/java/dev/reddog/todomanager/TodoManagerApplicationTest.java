package dev.reddog.todomanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import dev.reddog.todomanager.application.TodoService;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TodoManagerApplicationTest {

  @Autowired private MockMvc mvc;
  @Autowired private TodoService todos;
  @LocalServerPort private int port;

  @Test
  void rendersHomePage() throws Exception {
    var response =
        mvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(view().name("home"))
            .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
            .andReturn()
            .getResponse();

    assertThat(response.getContentAsString()).contains(">All lists</h1>");
  }

  @Test
  void reportsHealth() throws Exception {
    mvc.perform(get("/health"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string("UP"));
  }

  @Test
  void returnsNotFoundForUnknownPath() throws Exception {
    mvc.perform(get("/missing")).andExpect(status().isNotFound());
  }

  @Test
  void directNavigationToPopulatedWorkspaceRendersCsrfFormsForNewSession() throws Exception {
    var listId = todos.createList("Direct visit");
    todos.addItem(listId, "Existing task");
    var sidebarLists =
        IntStream.range(0, 12)
            .mapToObj(index -> todos.createList("Sidebar list " + index))
            .toList();
    var connection =
        (HttpURLConnection)
            URI.create("http://127.0.0.1:" + port + "/lists/" + listId).toURL().openConnection();
    connection.setConnectTimeout(5000);
    connection.setReadTimeout(5000);
    connection.setRequestProperty("Accept", "text/html");

    try (var body = connection.getInputStream()) {
      assertThat(connection.getResponseCode()).isEqualTo(200);
      assertThat(connection.getHeaderField("Set-Cookie")).contains("JSESSIONID=");
      assertThat(new String(body.readAllBytes(), StandardCharsets.UTF_8))
          .contains("Direct visit", "Existing task", "name=\"_csrf\"", "</html>");
    } finally {
      connection.disconnect();
      todos.deleteList(listId);
      sidebarLists.forEach(todos::deleteList);
    }
  }
}
