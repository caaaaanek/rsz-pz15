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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReviewServiceImplTest {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 10, 2, 18, 30);

    private final ReviewRepository repository = mock(ReviewRepository.class);
    private final MovieRepository movieRepository = mock(MovieRepository.class);
    private final ReviewMapper mapper = mock(ReviewMapper.class);
    private final ReviewService service = new ReviewServiceImpl(repository, movieRepository, mapper);

    private Review review(Long id, Long movieId) {
        return new Review(id, movieId, "Олена К.", 10, "Поезія на екрані", "Текст", CREATED);
    }

    private ReviewCardDto cardFor(Review r) {
        ReviewCardDto card = new ReviewCardDto(r.getId(), r.getMovieId(), r.getAuthor(), r.getRating(), r.getTitle());
        when(mapper.toCard(r)).thenReturn(card);
        return card;
    }

    private ReviewDetailDto detail(Long id) {
        return new ReviewDetailDto(id, 1L, "Олена К.", 10, "Поезія на екрані", "Текст", CREATED);
    }

    private ReviewRequest request(Long movieId) {
        return new ReviewRequest(movieId, "Богдан Р.", 9, "Культова класика", "Новий текст");
    }

    private void movieExists(Long id) {
        when(movieRepository.findById(id)).thenReturn(Optional.of(new Movie()));
    }

    @Test
    void findAll_withoutMovieId_returnsCardsFromMapper() {
        Review first = review(1L, 1L);
        Review second = review(2L, 2L);
        when(repository.findAll()).thenReturn(List.of(first, second));
        ReviewCardDto firstCard = cardFor(first);
        ReviewCardDto secondCard = cardFor(second);

        assertThat(service.findAll(null)).containsExactly(firstCard, secondCard);
        verify(repository, never()).findByMovieId(any());
    }

    @Test
    void findAll_withMovieId_usesRepositoryFilter() {
        Review first = review(1L, 1L);
        when(repository.findByMovieId(1L)).thenReturn(List.of(first));
        ReviewCardDto firstCard = cardFor(first);

        assertThat(service.findAll(1L)).containsExactly(firstCard);
        verify(repository).findByMovieId(1L);
    }

    @Test
    void findById_returnsDetailFromMapper() {
        Review first = review(1L, 1L);
        ReviewDetailDto firstDetail = detail(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(first));
        when(mapper.toDetail(first)).thenReturn(firstDetail);

        assertThat(service.findById(1L)).isSameAs(firstDetail);
    }

    @Test
    void findById_throwsWhenNotFound() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(ReviewNotFoundException.class)
                .hasMessage("Рецензію з id=999 не знайдено");
        verifyNoInteractions(mapper);
    }

    @Test
    void create_forExistingMovie_resetsIdSetsCreatedAtAndSaves() {
        movieExists(4L);
        ReviewRequest request = request(4L);
        Review fromMapper = new Review(42L, 4L, "Богдан Р.", 9, "Культова класика", "Новий текст", null);
        when(mapper.toDomain(request)).thenReturn(fromMapper);
        Long[] idAtSave = new Long[1];
        when(repository.save(fromMapper)).thenAnswer(inv -> {
            Review r = inv.getArgument(0);
            idAtSave[0] = r.getId();
            r.setId(6L);
            return r;
        });
        ReviewDetailDto createdDetail = detail(6L);
        when(mapper.toDetail(fromMapper)).thenReturn(createdDetail);
        LocalDateTime before = LocalDateTime.now();

        ReviewDetailDto created = service.create(request);

        assertThat(idAtSave[0]).isNull();
        assertThat(fromMapper.getCreatedAt()).isAfterOrEqualTo(before).isBeforeOrEqualTo(LocalDateTime.now());
        assertThat(created).isSameAs(createdDetail);
    }

    @Test
    void create_forMissingMovie_throwsAndDoesNotSave() {
        when(movieRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request(999L)))
                .isInstanceOf(MovieNotFoundException.class);
        verify(repository, never()).save(any());
        verifyNoInteractions(mapper);
    }

    @Test
    void update_existing_keepsIdAndOriginalCreatedAt() {
        ReviewRequest request = request(1L);
        Review fromMapper = new Review(null, 1L, "Богдан Р.", 9, "Культова класика", "Новий текст", null);
        when(repository.findById(1L)).thenReturn(Optional.of(review(1L, 1L)));
        movieExists(1L);
        when(mapper.toDomain(request)).thenReturn(fromMapper);
        when(repository.save(fromMapper)).thenAnswer(inv -> inv.getArgument(0));
        ReviewDetailDto updatedDetail = detail(1L);
        when(mapper.toDetail(fromMapper)).thenReturn(updatedDetail);

        ReviewDetailDto updated = service.update(1L, request);

        assertThat(fromMapper.getId()).isEqualTo(1L);
        assertThat(fromMapper.getCreatedAt()).isEqualTo(CREATED);
        assertThat(updated).isSameAs(updatedDetail);
    }

    @Test
    void update_missingReview_throws() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, request(1L)))
                .isInstanceOf(ReviewNotFoundException.class);
        verify(repository, never()).save(any());
        verifyNoInteractions(mapper);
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
        verifyNoInteractions(mapper);
    }

    @Test
    void delete_missing_throws() {
        when(repository.deleteById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(999L))
                .isInstanceOf(ReviewNotFoundException.class);
    }
}
