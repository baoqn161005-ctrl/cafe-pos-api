package com.cafepos.demo.config;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.cafepos.demo.entity.Category;
import com.cafepos.demo.entity.Drink;
import com.cafepos.demo.entity.Role;
import com.cafepos.demo.entity.ShiftType;
import com.cafepos.demo.entity.User;
import com.cafepos.demo.repository.CategoryRepository;
import com.cafepos.demo.repository.DrinkRepository;
import com.cafepos.demo.repository.UserRepository;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final DrinkRepository drinkRepository;

    public DataSeeder(
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            DrinkRepository drinkRepository) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.drinkRepository = drinkRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.saveAll(List.of(
                // Mật khẩu tạm dạng giả lập; Chặng 4 sẽ đổi sang mã hóa BCrypt
                new User("admin", "Quản lý Quán", "TEMP_HASH_ADMIN", Role.ADMIN, null),
                new User("ca_sang", "Nhân viên Ca Sáng", "TEMP_HASH_SANG", Role.STAFF, ShiftType.MORNING),
                new User("ca_trua", "Nhân viên Ca Trưa", "TEMP_HASH_TRUA", Role.STAFF, ShiftType.AFTERNOON),
                new User("ca_toi", "Nhân viên Ca Tối", "TEMP_HASH_TOI", Role.STAFF, ShiftType.EVENING)
            ));
        }

        if (categoryRepository.count() == 0 && drinkRepository.count() == 0) {
            Category caPhe = categoryRepository.save(new Category("Cà phê", 1));
            Category traSua = categoryRepository.save(new Category("Trà sữa", 2));
            Category traTraiCay = categoryRepository.save(new Category("Trà trái cây", 3));

            drinkRepository.saveAll(List.of(
                new Drink(caPhe, "Cà phê đen đá", BigDecimal.valueOf(20000), true),
                new Drink(caPhe, "Cà phê sữa đá", BigDecimal.valueOf(25000), true),
                new Drink(caPhe, "Bạc xỉu", BigDecimal.valueOf(29000), true),

                new Drink(traSua, "Trà sữa truyền thống", BigDecimal.valueOf(30000), true),
                new Drink(traSua, "Trà sữa ô long", BigDecimal.valueOf(32000), true),
                new Drink(traSua, "Trà sữa matcha", BigDecimal.valueOf(35000), true),
                new Drink(traSua, "Sữa tươi trân châu đường đen", BigDecimal.valueOf(35000), true),

                new Drink(traTraiCay, "Trà đào cam sả", BigDecimal.valueOf(35000), true),
                new Drink(traTraiCay, "Trà vải", BigDecimal.valueOf(32000), true),
                new Drink(traTraiCay, "Trà dâu tằm", BigDecimal.valueOf(35000), false) // Đang tạm ẩn để test lọc
            ));
        }
    }
}
