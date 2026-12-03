package ru.ormcourse.platform.catalog;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.ormcourse.platform.PostgresIntegrationTest;

class CatalogControllerIntegrationTest extends PostgresIntegrationTest {
  @Autowired MockMvc mvc;

  @Test
  void createsAndReadsCourseStructureAndSchedule() throws Exception {
    String suffix = Long.toString(System.nanoTime());
    String teacher =
        mvc.perform(
                post("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {"name":"Teacher","email":"teacher-%s@example.test","role":"TEACHER"}
                        """
                            .formatted(suffix)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long teacherId =
        new com.fasterxml.jackson.databind.ObjectMapper().readTree(teacher).get("id").asLong();
    String category =
        mvc.perform(
                post("/api/categories")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {"name":"Category %s","description":"Test"}
                        """
                            .formatted(suffix)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long categoryId =
        new com.fasterxml.jackson.databind.ObjectMapper().readTree(category).get("id").asLong();
    String course =
        mvc.perform(
                post("/api/courses")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
{"title":"Hibernate","description":"ORM course","teacherId":%d,"categoryId":%d}
"""
                            .formatted(teacherId, categoryId)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long courseId =
        new com.fasterxml.jackson.databind.ObjectMapper().readTree(course).get("id").asLong();
    String module =
        mvc.perform(
                post("/api/courses/{id}/modules", courseId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {"title":"Persistence","description":"Basics","position":0}
                        """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long moduleId =
        new com.fasterxml.jackson.databind.ObjectMapper().readTree(module).get("id").asLong();
    String lesson =
        mvc.perform(
                post("/api/modules/{id}/lessons", moduleId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {"title":"Lazy loading","content":"Read about proxies","position":0}
                        """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    long lessonId =
        new com.fasterxml.jackson.databind.ObjectMapper().readTree(lesson).get("id").asLong();
    mvc.perform(
            post("/api/lessons/{id}/materials", lessonId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"title":"Docs","url":"https://example.test/orm","materialType":"LINK"}
                    """))
        .andExpect(status().isCreated());
    mvc.perform(
            post("/api/courses/{id}/schedule", courseId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
{"lessonId":%d,"startsAt":"2026-12-10T10:00:00","endsAt":"2026-12-10T11:00:00","location":"Online"}
"""
                        .formatted(lessonId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.startsAt", is("2026-12-10T10:00:00")));
    mvc.perform(get("/api/courses/{id}", courseId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.teacherId", is((int) teacherId)))
        .andExpect(jsonPath("$.categoryId", is((int) categoryId)))
        .andExpect(jsonPath("$.modules[0].lessons[0].materials[0].title", is("Docs")));
    mvc.perform(get("/api/courses"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].id", hasItem((int) courseId)));
  }
}
