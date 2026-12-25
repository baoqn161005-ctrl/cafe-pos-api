package com.cafepos.demo.topping;

import com.cafepos.demo.topping.dto.ToppingRequest;
import com.cafepos.demo.topping.dto.ToppingResponse;
import com.cafepos.demo.topping.dto.UpdateToppingRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// File: controller/ToppingController.java
@RestController
@RequestMapping("/api/toppings")
public class ToppingController {

    private final ToppingService toppingService;

    public ToppingController(ToppingService toppingService) {
        this.toppingService = toppingService;
    }

    @GetMapping
    public List<ToppingResponse> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return toppingService.list(activeOnly);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ToppingResponse create(@Valid @RequestBody ToppingRequest request) {
        return toppingService.create(request);
    }

    @PatchMapping("/{id}")
    public ToppingResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateToppingRequest request) {
        return toppingService.update(id, request);
    }
}
