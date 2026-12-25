package com.cafepos.demo.topping;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.exception.ConflictException;
import com.cafepos.demo.exception.NotFoundException;
import com.cafepos.demo.topping.dto.ToppingRequest;
import com.cafepos.demo.topping.dto.ToppingResponse;
import com.cafepos.demo.topping.dto.UpdateToppingRequest;
import com.cafepos.demo.topping.entity.Topping;
import com.cafepos.demo.topping.repository.ToppingRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// File: service/ToppingService.java
@Service
public class ToppingService {

    private final ToppingRepository toppingRepository;
    private final AuditLogService auditLogService;

    public ToppingService(ToppingRepository toppingRepository, AuditLogService auditLogService) {
        this.toppingRepository = toppingRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<ToppingResponse> list(boolean activeOnly) {
        List<Topping> rows = activeOnly
            ? toppingRepository.findByActiveTrueOrderByNameAsc()
            : toppingRepository.findAllByOrderByNameAsc();
        return rows.stream().map(ToppingResponse::from).toList();
    }

    @Transactional
    public ToppingResponse create(ToppingRequest req) {
        String name = req.name().trim();
        if (toppingRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Topping '" + name + "' đã tồn tại");
        }
        Topping saved = toppingRepository.save(new Topping(name, req.price(), true));
        auditLogService.recordCurrentActor(
            AuditAction.TOPPING_CREATE, "TOPPING", saved.getId(), saved.getName(), null,
            AuditLogService.snapshot("name", saved.getName(), "price", saved.getPrice(), "active", saved.isActive()),
            "Thêm topping " + saved.getName() + " (" + saved.getPrice() + "₫)"
        );
        return ToppingResponse.from(saved);
    }

    @Transactional
    public ToppingResponse update(Long id, UpdateToppingRequest req) {
        Topping topping = toppingRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy topping id: " + id));
        var oldSnapshot = AuditLogService.snapshot(
            "name", topping.getName(), "price", topping.getPrice(), "active", topping.isActive());
        if (req.name() != null) {
            String name = req.name().trim();
            if (name.isEmpty()) throw new BadRequestException("Tên topping không được để trống");
            if (toppingRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
                throw new ConflictException("Topping '" + name + "' đã tồn tại");
            }
            topping.setName(name);
        }
        if (req.price() != null) topping.setPrice(req.price());
        if (req.active() != null) topping.setActive(req.active());
        Topping saved = toppingRepository.save(topping);
        auditLogService.recordCurrentActor(
            AuditAction.TOPPING_UPDATE, "TOPPING", saved.getId(), saved.getName(), oldSnapshot,
            AuditLogService.snapshot("name", saved.getName(), "price", saved.getPrice(), "active", saved.isActive()),
            "Cập nhật topping " + saved.getName()
        );
        return ToppingResponse.from(saved);
    }
}
