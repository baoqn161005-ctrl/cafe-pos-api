package com.cafepos.demo.category;

import com.cafepos.demo.audit.AuditLogService;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.category.dto.CategoryResponse;
import com.cafepos.demo.category.dto.CreateCategoryRequest;
import com.cafepos.demo.category.dto.UpdateCategoryRequest;
import com.cafepos.demo.category.entity.Category;
import com.cafepos.demo.category.repository.CategoryRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final AuditLogService auditLogService;

    public CategoryService(CategoryRepository categoryRepository, AuditLogService auditLogService) {
        this.categoryRepository = categoryRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest req) {
        String name = req.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Nhóm món đã tồn tại: " + name);
        }
        int order = req.displayOrder() != null ? req.displayOrder() : 0;
        Category saved = categoryRepository.save(new Category(name, order));
        auditLogService.recordCurrentActor(
            AuditAction.CATEGORY_CREATE, "CATEGORY", saved.getId(), saved.getName(), null,
            AuditLogService.snapshot("name", saved.getName(), "displayOrder", saved.getDisplayOrder(), "active", saved.isActive()),
            "Thêm nhóm món " + saved.getName()
        );
        return CategoryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAll(boolean activeOnly) {
        List<Category> categories = activeOnly
            ? categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc()
            : categoryRepository.findAllByOrderByDisplayOrderAscNameAsc();
        return categories.stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getById(Long id) {
        return CategoryResponse.from(findOrThrow(id));
    }

    @Transactional
    public CategoryResponse update(Long id, UpdateCategoryRequest req) {
        Category category = findOrThrow(id);
        var oldSnapshot = AuditLogService.snapshot(
            "name", category.getName(), "displayOrder", category.getDisplayOrder(), "active", category.isActive());

        if (req.name() != null && !req.name().isBlank()) {
            String trimmed = req.name().trim();
            if (categoryRepository.existsByNameIgnoreCaseAndIdNot(trimmed, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Tên nhóm món đã tồn tại: " + trimmed);
            }
            category.setName(trimmed);
        }
        if (req.displayOrder() != null) {
            category.setDisplayOrder(req.displayOrder());
        }
        if (req.active() != null) {
            category.setActive(req.active());
        }

        Category saved = categoryRepository.save(category);
        auditLogService.recordCurrentActor(
            AuditAction.CATEGORY_UPDATE, "CATEGORY", saved.getId(), saved.getName(), oldSnapshot,
            AuditLogService.snapshot("name", saved.getName(), "displayOrder", saved.getDisplayOrder(), "active", saved.isActive()),
            "Cập nhật nhóm món " + saved.getName()
        );
        return CategoryResponse.from(saved);
    }

    private Category findOrThrow(Long id) {
        return categoryRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhóm món id: " + id));
    }
}
