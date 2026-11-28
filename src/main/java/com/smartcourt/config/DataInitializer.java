package com.smartcourt.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Placeholder cho việc khởi tạo dữ liệu mẫu.
 * Operating hours được tự động tạo khi Admin tạo Venue mới (xem VenueService).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    @Override
    public void run(String... args) {
        // Operating hours tạo tự động cùng Venue — không cần seed ở đây.
    }
}
