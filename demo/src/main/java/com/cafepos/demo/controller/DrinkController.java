package com.cafepos.demo.controller;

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

import com.cafepos.demo.dto.CreateDrinkRequest;
import com.cafepos.demo.dto.DrinkResponse;
import com.cafepos.demo.dto.UpdateDrinkRequest;
import com.cafepos.demo.service.DrinkService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/drinks")
public class DrinkController {

    private final DrinkService drinkService;

    public DrinkController(DrinkService drinkService) {
        this.drinkService = drinkService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DrinkResponse create(@Valid @RequestBody CreateDrinkRequest request) {
        return drinkService.create(request);
    }

    @GetMapping
    public List<DrinkResponse> getAll(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return drinkService.getAll(categoryId, activeOnly);
    }

    @GetMapping("/{id}")
    public DrinkResponse getById(@PathVariable Long id) {
        return drinkService.getById(id);
    }

    @PatchMapping("/{id}")
    public DrinkResponse update(@PathVariable Long id, @Valid @RequestBody UpdateDrinkRequest request) {
        return drinkService.update(id, request);
    }
}
