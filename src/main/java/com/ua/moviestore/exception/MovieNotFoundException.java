package com.ua.moviestore.exception;

// 404 формує GlobalExceptionHandler зі структурованим тілом ErrorResponse
public class MovieNotFoundException extends RuntimeException {
    public MovieNotFoundException(Long id) {
        super("Фільм з id=" + id + " не знайдено");
    }
}
