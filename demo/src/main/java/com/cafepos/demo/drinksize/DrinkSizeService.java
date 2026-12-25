package com.cafepos.demo.drinksize;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.drink.entity.Drink;
import com.cafepos.demo.drink.repository.DrinkRepository;
import com.cafepos.demo.drinksize.dto.DrinkSizeRequest;
import com.cafepos.demo.drinksize.dto.DrinkSizeResponse;
import com.cafepos.demo.drinksize.dto.UpdateDrinkSizeRequest;
import com.cafepos.demo.drinksize.entity.DrinkSize;
import com.cafepos.demo.drinksize.repository.DrinkSizeRepository;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.exception.NotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// File: service/DrinkSizeService.java
@Service
public class DrinkSizeService {

    private final DrinkSizeRepository drinkSizeRepository;
    private final DrinkRepository drinkRepository;
    private final AuditLogService auditLogService;

    public DrinkSizeService(
            DrinkSizeRepository drinkSizeRepository,
            DrinkRepository drinkRepository,
            AuditLogService auditLogService) {
        this.drinkSizeRepository = drinkSizeRepository;
        this.drinkRepository = drinkRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<DrinkSizeResponse> list(Long drinkId, boolean activeOnly) {
        List<DrinkSize> rows;
        if (drinkId != null) {
            rows = activeOnly
                ? drinkSizeRepository.findActiveByDrinkIdOrderBySort(drinkId)
                : drinkSizeRepository.findByDrinkIdOrderBySort(drinkId);
        } else {
            rows = activeOnly
                ? drinkSizeRepository.findAllActiveWithDrink()
                : drinkSizeRepository.findAllWithDrink();
        }
        return rows.stream().map(DrinkSizeResponse::from).toList();
    }

    @Transactional
    public DrinkSizeResponse create(DrinkSizeRequest req) {
        Drink drink = drinkRepository.findById(req.drinkId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy món nước id: " + req.drinkId()));
        String name = req.name().trim();
        if (drinkSizeRepository.existsByDrinkIdAndNameIgnoreCase(drink.getId(), name)) {
            throw new ConflictException("Size '" + name + "' đã tồn tại ở món '" + drink.getName() + "'");
        }
        int order = req.sortOrder() != null ? req.sortOrder() : 0;
        DrinkSize saved = drinkSizeRepository.save(new DrinkSize(drink, name, req.price(), order, true));
        auditLogService.recordCurrentActor(
            AuditAction.DRINK_SIZE_CREATE,
            "DRINK_SIZE",
            saved.getId(),
            drink.getName() + " - " + saved.getName(),
            null,
            AuditLogService.snapshot("name", saved.getName(), "price", saved.getPrice(), "sortOrder", saved.getSortOrder(), "active", saved.isActive()),
            "Thêm size " + saved.getName() + " cho " + drink.getName() + " (" + saved.getPrice() + "₫)"
        );
        return DrinkSizeResponse.from(saved);
    }

    @Transactional
    public DrinkSizeResponse update(Long id, UpdateDrinkSizeRequest req) {
        DrinkSize size = drinkSizeRepository.findByIdWithDrink(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy size id: " + id));
        var oldSnapshot = AuditLogService.snapshot(
            "name", size.getName(), "price", size.getPrice(), "sortOrder", size.getSortOrder(), "active", size.isActive());
        var oldPrice = size.getPrice();
        if (req.name() != null) {
            String name = req.name().trim();
            if (name.isEmpty()) throw new BadRequestException("Tên size không được để trống");
            if (drinkSizeRepository.existsByDrinkIdAndNameIgnoreCaseAndIdNot(size.getDrink().getId(), name, id)) {
                throw new ConflictException("Size '" + name + "' đã tồn tại ở món này");
            }
            size.setName(name);
        }
        if (req.price() != null) size.setPrice(req.price());
        if (req.sortOrder() != null) size.setSortOrder(req.sortOrder());
        if (req.active() != null) size.setActive(req.active());
        DrinkSize saved = drinkSizeRepository.save(size);
        auditLogService.recordCurrentActor(
            AuditAction.DRINK_SIZE_UPDATE,
            "DRINK_SIZE",
            saved.getId(),
            saved.getDrink().getName() + " - " + saved.getName(),
            oldSnapshot,
            AuditLogService.snapshot("name", saved.getName(), "price", saved.getPrice(), "sortOrder", saved.getSortOrder(), "active", saved.isActive()),
            "Cập nhật size " + saved.getName() + " (" + saved.getDrink().getName() + "): " + oldPrice + "₫ -> " + saved.getPrice() + "₫"
        );
        return DrinkSizeResponse.from(saved);
    }
}
