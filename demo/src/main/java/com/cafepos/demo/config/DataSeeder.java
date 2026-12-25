package com.cafepos.demo.config;

import com.cafepos.demo.category.entity.Category;
import com.cafepos.demo.category.repository.CategoryRepository;
import com.cafepos.demo.drink.entity.Drink;
import com.cafepos.demo.drink.repository.DrinkRepository;
import com.cafepos.demo.drinksize.entity.DrinkSize;
import com.cafepos.demo.drinksize.repository.DrinkSizeRepository;
import com.cafepos.demo.shift.entity.ShiftType;
import com.cafepos.demo.topping.entity.Topping;
import com.cafepos.demo.topping.repository.ToppingRepository;
import com.cafepos.demo.user.entity.Role;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final DrinkRepository drinkRepository;
    private final DrinkSizeRepository drinkSizeRepository;
    private final ToppingRepository toppingRepository;
    private final PasswordEncoder passwordEncoder;
    public DataSeeder(
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            DrinkRepository drinkRepository,
            DrinkSizeRepository drinkSizeRepository,
            ToppingRepository toppingRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.drinkRepository = drinkRepository;
        this.drinkSizeRepository = drinkSizeRepository;
        this.toppingRepository = toppingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.saveAll(List.of(
                new User("admin", "Quản lý Quán", passwordEncoder.encode("Admin123!"), Role.ADMIN, null),
                new User("ca_sang", "Nhân viên Ca Sáng", passwordEncoder.encode("Sang123!"), Role.STAFF, ShiftType.MORNING),
                new User("ca_trua", "Nhân viên Ca Trưa", passwordEncoder.encode("Trua123!"), Role.STAFF, ShiftType.AFTERNOON),
                new User("ca_toi", "Nhân viên Ca Tối", passwordEncoder.encode("Toi123!"), Role.STAFF, ShiftType.EVENING)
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

        if (toppingRepository.count() == 0) {
            toppingRepository.saveAll(List.of(
                new Topping("Trân châu đen", new BigDecimal("5000"), true),
                new Topping("Thạch dừa", new BigDecimal("5000"), true),
                new Topping("Pudding trứng", new BigDecimal("7000"), true),
                new Topping("Kem cheese", new BigDecimal("10000"), true)
            ));
        }

        if (drinkSizeRepository.count() == 0) {
            List<Drink> drinks = drinkRepository.findAllWithCategory();
            drinks.stream()
                .filter(drink -> drink.getName().equals("Trà sữa truyền thống"))
                .findFirst()
                .ifPresent(drink -> drinkSizeRepository.saveAll(List.of(
                    new DrinkSize(drink, "M", new BigDecimal("30000"), 1, true),
                    new DrinkSize(drink, "L", new BigDecimal("35000"), 2, true)
                )));
            drinks.stream()
                .filter(drink -> drink.getName().equals("Trà sữa ô long"))
                .findFirst()
                .ifPresent(drink -> drinkSizeRepository.saveAll(List.of(
                    new DrinkSize(drink, "M", new BigDecimal("32000"), 1, true),
                    new DrinkSize(drink, "L", new BigDecimal("37000"), 2, true)
                )));
        }
    }
}
