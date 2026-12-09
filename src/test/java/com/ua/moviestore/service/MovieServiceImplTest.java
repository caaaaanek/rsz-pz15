package com.ua.moviestore.service;

import com.ua.moviestore.domain.Movie;
import com.ua.moviestore.exception.MovieNotFoundException;
import com.ua.moviestore.repository.MovieRepository;
import com.ua.moviestore.service.mapper.MovieMapper;
import com.ua.moviestore.web.dto.MovieCardDto;
import com.ua.moviestore.web.dto.MovieDetailDto;
import com.ua.moviestore.web.dto.MovieRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MovieServiceImplTest {

    private final MovieRepository repository = mock(MovieRepository.class);
    private final MovieMapper mapper = mock(MovieMapper.class);
    private final MovieService service = new MovieServiceImpl(repository, mapper);

    private Movie movie(Long id, String title, String genre, Double rating) {
        return new Movie(id, title, "Режисер", new BigDecimal("150.00"), 2020, 120,
                "/posters/x.jpg", "Опис", genre, rating);
    }

    private MovieCardDto cardFor(Movie m) {
        MovieCardDto card = new MovieCardDto(m.getId(), m.getTitle(), m.getDirector(),
                m.getPrice(), m.getPosterUrl(), m.getRating());
        when(mapper.toCard(m)).thenReturn(card);
        return card;
    }

    private MovieDetailDto detail(Long id, String title) {
        return new MovieDetailDto(id, title, "Режисер", new BigDecimal("150.00"), 2020, 120,
                "/posters/x.jpg", "Опис", "Драма", 7.0);
    }

    private MovieRequest request() {
        return new MovieRequest("Памфір", "Дмитро Сухолиткий-Собчук", new BigDecimal("159.00"),
                2022, 102, "/posters/pamfir.jpg", "Опис", "Трилер", 7.4);
    }

    @Test
    void findAll_withoutFilters_returnsCardsFromMapperInOrder() {
        Movie matrix = movie(1L, "Матриця", "Бойовик", 8.7);
        Movie pamfir = movie(2L, "Памфір", "Трилер", 7.4);
        when(repository.findAll()).thenReturn(List.of(matrix, pamfir));
        MovieCardDto matrixCard = cardFor(matrix);
        MovieCardDto pamfirCard = cardFor(pamfir);

        List<MovieCardDto> cards = service.findAll(null, null);

        assertThat(cards).containsExactly(matrixCard, pamfirCard);
    }

    @Test
    void findAll_withGenre_usesRepositoryFilter() {
        Movie tini = movie(1L, "Тіні", "Драма", 7.7);
        when(repository.findByGenre("Драма")).thenReturn(List.of(tini));
        MovieCardDto tiniCard = cardFor(tini);

        List<MovieCardDto> cards = service.findAll("Драма", null);

        assertThat(cards).containsExactly(tiniCard);
        verify(repository).findByGenre("Драма");
        verify(repository, never()).findAll();
    }

    @Test
    void findAll_withMinRating_mapsOnlyRatedAtLeastMin() {
        Movie matrix = movie(1L, "Матриця", "Бойовик", 8.7);
        Movie pamfir = movie(2L, "Памфір", "Трилер", 7.4);
        Movie unrated = movie(3L, "Без рейтингу", "Драма", null);
        Movie boundary = movie(4L, "Рівно межа", "Драма", 8.0);
        when(repository.findAll()).thenReturn(List.of(matrix, pamfir, unrated, boundary));
        MovieCardDto matrixCard = cardFor(matrix);
        MovieCardDto boundaryCard = cardFor(boundary);

        List<MovieCardDto> cards = service.findAll(null, 8.0);

        assertThat(cards).containsExactly(matrixCard, boundaryCard);
        verify(mapper, never()).toCard(pamfir);
        verify(mapper, never()).toCard(unrated);
    }

    @Test
    void findAll_withGenreAndMinRating_combinesFilters() {
        Movie matrix = movie(1L, "Матриця", "Бойовик", 8.7);
        Movie weak = movie(2L, "Слабкий бойовик", "Бойовик", 5.0);
        when(repository.findByGenre("Бойовик")).thenReturn(List.of(matrix, weak));
        MovieCardDto matrixCard = cardFor(matrix);

        List<MovieCardDto> cards = service.findAll("Бойовик", 8.0);

        assertThat(cards).containsExactly(matrixCard);
        verify(mapper, never()).toCard(weak);
    }

    @Test
    void findById_returnsDetailFromMapper() {
        Movie matrix = movie(1L, "Матриця", "Бойовик", 8.7);
        MovieDetailDto matrixDetail = detail(1L, "Матриця");
        when(repository.findById(1L)).thenReturn(Optional.of(matrix));
        when(mapper.toDetail(matrix)).thenReturn(matrixDetail);

        assertThat(service.findById(1L)).isSameAs(matrixDetail);
    }

    @Test
    void findById_throwsWhenNotFound() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessage("Фільм з id=999 не знайдено");
        verifyNoInteractions(mapper);
    }

    @Test
    void create_resetsIdBeforeSaveAndReturnsMappedSavedMovie() {
        MovieRequest request = request();
        Movie fromMapper = movie(42L, "Памфір", "Трилер", 7.4);
        when(mapper.toDomain(request)).thenReturn(fromMapper);
        Long[] idAtSave = new Long[1];
        when(repository.save(fromMapper)).thenAnswer(inv -> {
            Movie m = inv.getArgument(0);
            idAtSave[0] = m.getId();
            m.setId(6L);
            return m;
        });
        MovieDetailDto createdDetail = detail(6L, "Памфір");
        when(mapper.toDetail(fromMapper)).thenReturn(createdDetail);

        MovieDetailDto created = service.create(request);

        assertThat(idAtSave[0]).isNull();
        assertThat(created).isSameAs(createdDetail);
    }

    @Test
    void update_existing_setsIdFromPathBeforeSave() {
        MovieRequest request = request();
        Movie fromMapper = movie(null, "Памфір", "Трилер", 7.4);
        when(repository.findById(1L)).thenReturn(Optional.of(movie(1L, "Старе", "Драма", 7.0)));
        when(mapper.toDomain(request)).thenReturn(fromMapper);
        when(repository.save(fromMapper)).thenAnswer(inv -> inv.getArgument(0));
        MovieDetailDto updatedDetail = detail(1L, "Памфір");
        when(mapper.toDetail(fromMapper)).thenReturn(updatedDetail);

        MovieDetailDto updated = service.update(1L, request);

        assertThat(fromMapper.getId()).isEqualTo(1L);
        assertThat(updated).isSameAs(updatedDetail);
    }

    @Test
    void update_missing_throwsAndDoesNotSave() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, request()))
                .isInstanceOf(MovieNotFoundException.class);
        verify(repository, never()).save(any());
        verifyNoInteractions(mapper);
    }

    @Test
    void delete_existing_callsRepository() {
        when(repository.deleteById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
        verifyNoInteractions(mapper);
    }

    @Test
    void delete_missing_throws() {
        when(repository.deleteById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(999L))
                .isInstanceOf(MovieNotFoundException.class);
    }
}
