package com.cafepos.demo.topping;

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

    public ToppingService(ToppingRepository toppingRepository) {
        this.toppingRepository = toppingRepository;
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
        return ToppingResponse.from(toppingRepository.save(new Topping(name, req.price(), true)));
    }

    @Transactional
    public ToppingResponse update(Long id, UpdateToppingRequest req) {
        Topping topping = toppingRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy topping id: " + id));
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
        return ToppingResponse.from(toppingRepository.save(topping));
    }
}
