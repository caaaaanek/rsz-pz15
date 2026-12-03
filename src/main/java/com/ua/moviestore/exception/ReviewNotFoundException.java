package com.ua.moviestore.exception;

// 404 формує GlobalExceptionHandler зі структурованим тілом ErrorResponse
public class ReviewNotFoundException extends RuntimeException {
    public ReviewNotFoundException(Long id) {
        super("Рецензію з id=" + id + " не знайдено");
    }
}
