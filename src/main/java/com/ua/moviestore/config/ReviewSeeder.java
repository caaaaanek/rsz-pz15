package com.ua.moviestore.config;

import com.ua.moviestore.domain.Review;
import com.ua.moviestore.repository.ReviewRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Order(2)
public class ReviewSeeder implements ApplicationRunner {

    private final ReviewRepository repository;

    public ReviewSeeder(ReviewRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        repository.save(new Review(null, 1L, "Олена К.", 10, "Поезія на екрані",
                "Кожен кадр — як картина, а музика тримає до останньої хвилини.",
                LocalDateTime.of(2026, 10, 2, 18, 30)));
        repository.save(new Review(null, 1L, "Андрій М.", 8, "Класика, яку варто знати",
                "Не найлегший для перегляду фільм, але дуже атмосферний.",
                LocalDateTime.of(2026, 10, 5, 21, 10)));
        repository.save(new Review(null, 2L, "Ірина Т.", 9, "Космос і почуття",
                "Наукова частина вражає, а сцена з повідомленнями — найсильніша.",
                LocalDateTime.of(2026, 10, 12, 20, 0)));
        repository.save(new Review(null, 3L, "Максим Д.", 9, "Смішно й тепло",
                "Чудова комедія про стосунки матері й сина, багато впізнаваних моментів.",
                LocalDateTime.of(2026, 11, 1, 19, 45)));
        repository.save(new Review(null, 5L, "Софія Л.", 8, "Напружено до кінця",
                "Сильна головна роль і неймовірна атмосфера Маланки.",
                LocalDateTime.of(2026, 11, 20, 22, 15)));
    }
}
