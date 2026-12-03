package com.ua.moviestore.service;

import com.ua.moviestore.domain.Movie;
import com.ua.moviestore.domain.Review;
import com.ua.moviestore.exception.MovieNotFoundException;
import com.ua.moviestore.exception.ReviewNotFoundException;
import com.ua.moviestore.repository.MovieRepository;
import com.ua.moviestore.repository.ReviewRepository;
import com.ua.moviestore.service.mapper.ReviewMapper;
import com.ua.moviestore.web.dto.ReviewCardDto;
import com.ua.moviestore.web.dto.ReviewDetailDto;
import com.ua.moviestore.web.dto.ReviewRequest;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// модульний тест: обидва репозиторії — mock, маппер справжній
class ReviewServiceImplTest {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 10, 2, 18, 30);

    private final ReviewRepository repository = mock(ReviewRepository.class);
    private final MovieRepository movieRepository = mock(MovieRepository.class);
    private final ReviewMapper mapper = new ReviewMapper();
    private final ReviewService service = new ReviewServiceImpl(repository, movieRepository, mapper);

    private Review review(Long id, Long movieId) {
        return new Review(id, movieId, "Олена К.", 10, "Поезія на екрані", "Текст", CREATED);
    }

    private ReviewRequest request(Long movieId) {
        return new ReviewRequest(movieId, "Богдан Р.", 9, "Культова класика", "Новий текст");
    }

    private void movieExists(Long id) {
        when(movieRepository.findById(id)).thenReturn(Optional.of(new Movie()));
    }

    @Test
    void findAll_withoutMovieId_returnsAll() {
        when(repository.findAll()).thenReturn(List.of(review(1L, 1L), review(2L, 2L)));

        List<ReviewCardDto> cards = service.findAll(null);

        assertThat(cards).hasSize(2);
        verify(repository, never()).findByMovieId(any());
    }

    @Test
    void findAll_withMovieId_usesRepositoryFilter() {
        when(repository.findByMovieId(1L)).thenReturn(List.of(review(1L, 1L)));

        List<ReviewCardDto> cards = service.findAll(1L);

        assertThat(cards).extracting(ReviewCardDto::movieId).containsExactly(1L);
        verify(repository).findByMovieId(1L);
    }

    @Test
    void findById_returnsDetail() {
        when(repository.findById(1L)).thenReturn(Optional.of(review(1L, 1L)));

        ReviewDetailDto detail = service.findById(1L);

        assertThat(detail.id()).isEqualTo(1L);
        assertThat(detail.text()).isEqualTo("Текст");
        assertThat(detail.createdAt()).isEqualTo(CREATED);
    }

    @Test
    void findById_throwsWhenNotFound() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(ReviewNotFoundException.class)
                .hasMessage("Рецензію з id=999 не знайдено");
    }

    @Test
    void create_forExistingMovie_setsCreatedAtAndSaves() {
        movieExists(4L);
        when(repository.save(any(Review.class))).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            r.setId(6L);
            return r;
        });
        LocalDateTime before = LocalDateTime.now();

        ReviewDetailDto created = service.create(request(4L));

        assertThat(created.id()).isEqualTo(6L);
        assertThat(created.movieId()).isEqualTo(4L);
        assertThat(created.createdAt()).isAfterOrEqualTo(before).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void create_forMissingMovie_throwsAndDoesNotSave() {
        when(movieRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request(999L)))
                .isInstanceOf(MovieNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void update_existing_keepsIdAndCreatedAt() {
        when(repository.findById(1L)).thenReturn(Optional.of(review(1L, 1L)));
        movieExists(1L);
        when(repository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        ReviewDetailDto updated = service.update(1L, request(1L));

        assertThat(updated.id()).isEqualTo(1L);
        assertThat(updated.title()).isEqualTo("Культова класика");
        assertThat(updated.createdAt()).isEqualTo(CREATED);
    }

    @Test
    void update_missingReview_throws() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, request(1L)))
                .isInstanceOf(ReviewNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void update_forMissingMovie_throws() {
        when(repository.findById(1L)).thenReturn(Optional.of(review(1L, 1L)));
        when(movieRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(1L, request(999L)))
                .isInstanceOf(MovieNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void delete_existing_callsRepository() {
        when(repository.deleteById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void delete_missing_throws() {
        when(repository.deleteById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(999L))
                .isInstanceOf(ReviewNotFoundException.class);
    }
}
