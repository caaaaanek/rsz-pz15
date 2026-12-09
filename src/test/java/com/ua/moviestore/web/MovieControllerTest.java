package com.ua.moviestore.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.moviestore.exception.MovieNotFoundException;
import com.ua.moviestore.service.MovieService;
import com.ua.moviestore.web.dto.MovieCardDto;
import com.ua.moviestore.web.dto.MovieDetailDto;
import com.ua.moviestore.web.dto.MovieRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MovieController.class)
class MovieControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MovieService movieService;

    private MovieDetailDto detail() {
        return new MovieDetailDto(1L, "Матриця", "Вачовські", new BigDecimal("179.00"), 1999, 136,
                "/posters/matrix.jpg", "Опис", "Бойовик", 8.7);
    }

    private MovieRequest validRequest() {
        return new MovieRequest("Матриця", "Вачовські", new BigDecimal("179.00"), 1999, 136,
                "/posters/matrix.jpg", "Опис", "Бойовик", 8.7);
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    @Test
    void list_returnsCards() throws Exception {
        when(movieService.findAll(null, null)).thenReturn(List.of(
                new MovieCardDto(1L, "Матриця", "Вачовські", new BigDecimal("179.00"),
                        "/posters/matrix.jpg", 8.7)));

        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Матриця"))
                .andExpect(jsonPath("$[0].rating").value(8.7));
    }

    @Test
    void list_passesGenreAndMinRatingToService() throws Exception {
        when(movieService.findAll("Бойовик", 8.0)).thenReturn(List.of());

        mockMvc.perform(get("/api/movies").param("genre", "Бойовик").param("minRating", "8"))
                .andExpect(status().isOk());
        verify(movieService).findAll("Бойовик", 8.0);
    }

    @Test
    void list_nonNumericMinRating_returns400() throws Exception {
        mockMvc.perform(get("/api/movies").param("minRating", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Некоректне значення параметра 'minRating'"));
        verifyNoInteractions(movieService);
    }

    @Test
    void getOne_returnsDetail() throws Exception {
        when(movieService.findById(1L)).thenReturn(detail());

        mockMvc.perform(get("/api/movies/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.genre").value("Бойовик"))
                .andExpect(jsonPath("$.durationMinutes").value(136));
    }

    @Test
    void getOne_missing_returns404WithErrorBody() throws Exception {
        when(movieService.findById(999L)).thenThrow(new MovieNotFoundException(999L));

        mockMvc.perform(get("/api/movies/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Фільм з id=999 не знайдено"))
                .andExpect(jsonPath("$.details").isEmpty());
    }

    @Test
    void getOne_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/movies/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некоректне значення параметра 'id'"));
    }

    @Test
    void create_returns201() throws Exception {
        when(movieService.create(any(MovieRequest.class))).thenReturn(detail());

        mockMvc.perform(post("/api/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_invalid_returns400WithDetails() throws Exception {
        String invalid = """
                { "title": "", "price": -5, "rating": 11 }
                """;

        mockMvc.perform(post("/api/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Помилка валідації вхідних даних"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details.length()").value(5))
                .andExpect(jsonPath("$.details", hasItems(
                        "title: назва обов'язкова",
                        "price: ціна має бути додатною",
                        "rating: рейтинг не може бути більшим за 10")));
        verifyNoInteractions(movieService);
    }

    @Test
    void create_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некоректне тіло запиту"));
    }

    @Test
    void update_returns200() throws Exception {
        when(movieService.update(eq(1L), any(MovieRequest.class))).thenReturn(detail());

        mockMvc.perform(put("/api/movies/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Матриця"));
    }

    @Test
    void update_missing_returns404() throws Exception {
        when(movieService.update(eq(999L), any(MovieRequest.class)))
                .thenThrow(new MovieNotFoundException(999L));

        mockMvc.perform(put("/api/movies/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void update_invalid_returns400() throws Exception {
        mockMvc.perform(put("/api/movies/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"title\": \"\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").isArray());
        verifyNoInteractions(movieService);
    }

    @Test
    void unsupportedMethod_returns405WithErrorBody() throws Exception {
        mockMvc.perform(delete("/api/movies"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"))
                .andExpect(jsonPath("$.message").value("Метод DELETE не підтримується для цього шляху"));
        verifyNoInteractions(movieService);
    }

    @Test
    void nonJsonBody_returns415WithErrorBody() throws Exception {
        mockMvc.perform(post("/api/movies").contentType(MediaType.TEXT_PLAIN).content("просто текст"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.details").isArray());
        verifyNoInteractions(movieService);
    }

    @Test
    void create_negativeYear_returns400() throws Exception {
        String invalid = """
                { "title": "A", "director": "B", "price": 10, "genre": "Драма", "year": -5, "durationMinutes": 0 }
                """;

        mockMvc.perform(post("/api/movies").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItems(
                        "year: рік має бути додатним", "durationMinutes: тривалість має бути додатною")));
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/movies/1"))
                .andExpect(status().isNoContent());
        verify(movieService).delete(1L);
    }

    @Test
    void delete_missing_returns404() throws Exception {
        doThrow(new MovieNotFoundException(999L)).when(movieService).delete(999L);

        mockMvc.perform(delete("/api/movies/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Фільм з id=999 не знайдено"));
    }
}
