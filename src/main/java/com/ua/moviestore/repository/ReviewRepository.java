package com.ua.moviestore.repository;

import com.ua.moviestore.domain.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository {

    List<Review> findAll();

    List<Review> findByMovieId(Long movieId);

    Optional<Review> findById(Long id);

    Review save(Review review);

    boolean deleteById(Long id);

    void deleteAll();
}
