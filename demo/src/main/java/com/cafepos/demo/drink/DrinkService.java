package com.cafepos.demo.drink;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.category.entity.Category;
import com.cafepos.demo.category.repository.CategoryRepository;
import com.cafepos.demo.drink.dto.CreateDrinkRequest;
import com.cafepos.demo.drink.dto.DrinkResponse;
import com.cafepos.demo.drink.dto.UpdateDrinkRequest;
import com.cafepos.demo.drink.entity.Drink;
import com.cafepos.demo.drink.repository.DrinkRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DrinkService {

    private final DrinkRepository drinkRepository;
    private final CategoryRepository categoryRepository;
    private final AuditLogService auditLogService;

    public DrinkService(
            DrinkRepository drinkRepository,
            CategoryRepository categoryRepository,
            AuditLogService auditLogService) {
        this.drinkRepository = drinkRepository;
        this.categoryRepository = categoryRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public DrinkResponse create(CreateDrinkRequest req) {
        Category category = findCategoryOrThrow(req.categoryId());
        String name = req.name().trim();

        if (drinkRepository.existsByCategoryIdAndNameIgnoreCase(category.getId(), name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Món '" + name + "' đã tồn tại trong nhóm '" + category.getName() + "'");
        }

        Drink saved = drinkRepository.save(new Drink(category, name, req.price(), true));
        auditLogService.recordCurrentActor(
            AuditAction.DRINK_CREATE, "DRINK", saved.getId(), saved.getName(), null,
            AuditLogService.snapshot("name", saved.getName(), "price", saved.getPrice(), "active", saved.isActive()),
            "Thêm món " + saved.getName() + " (" + saved.getPrice() + "₫)"
        );
        return DrinkResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DrinkResponse> getAll(Long categoryId, boolean activeOnly) {
        List<Drink> drinks;
        if (categoryId != null && activeOnly) {
            drinks = drinkRepository.findByCategoryIdAndActiveTrueWithCategory(categoryId);
        } else if (categoryId != null) {
            drinks = drinkRepository.findByCategoryIdWithCategory(categoryId);
        } else if (activeOnly) {
            drinks = drinkRepository.findActiveWithCategory();
        } else {
            drinks = drinkRepository.findAllWithCategory();
        }
        return drinks.stream().map(DrinkResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DrinkResponse getById(Long id) {
        Drink drink = drinkRepository.findByIdWithCategory(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy món nước id: " + id));
        return DrinkResponse.from(drink);
    }

    @Transactional
    public DrinkResponse update(Long id, UpdateDrinkRequest req) {
        Drink drink = drinkRepository.findByIdWithCategory(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy món nước id: " + id));
        var oldSnapshot = AuditLogService.snapshot(
            "name", drink.getName(), "price", drink.getPrice(), "active", drink.isActive());

        Category targetCategory = drink.getCategory();
        if (req.categoryId() != null && !req.categoryId().equals(targetCategory.getId())) {
            targetCategory = findCategoryOrThrow(req.categoryId());
        }

        String targetName = (req.name() != null && !req.name().isBlank())
            ? req.name().trim()
            : drink.getName();

        boolean categoryChanged = !targetCategory.getId().equals(drink.getCategory().getId());
        boolean nameChanged = !targetName.equalsIgnoreCase(drink.getName());
        if ((categoryChanged || nameChanged)
                && drinkRepository.existsByCategoryIdAndNameIgnoreCaseAndIdNot(targetCategory.getId(), targetName, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Món '" + targetName + "' đã tồn tại trong nhóm '" + targetCategory.getName() + "'");
        }

        drink.setCategory(targetCategory);
        drink.setName(targetName);
        if (req.price() != null) {
            drink.setPrice(req.price());
        }
        if (req.active() != null) {
            drink.setActive(req.active()); // Truyền false để tạm ẩn món hết hàng
        }

        Drink saved = drinkRepository.save(drink);
        auditLogService.recordCurrentActor(
            AuditAction.DRINK_UPDATE, "DRINK", saved.getId(), saved.getName(), oldSnapshot,
            AuditLogService.snapshot("name", saved.getName(), "price", saved.getPrice(), "active", saved.isActive()),
            "Cập nhật món " + saved.getName()
        );
        return DrinkResponse.from(saved);
    }

    private Category findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhóm món id: " + categoryId));
    }
}
