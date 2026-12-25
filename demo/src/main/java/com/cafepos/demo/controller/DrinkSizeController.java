package com.cafepos.demo.controller;

// File: controller/DrinkSizeController.java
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

import com.cafepos.demo.dto.DrinkSizeRequest;
import com.cafepos.demo.dto.DrinkSizeResponse;
import com.cafepos.demo.dto.UpdateDrinkSizeRequest;
import com.cafepos.demo.service.DrinkSizeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/drink-sizes")
public class DrinkSizeController {

    private final DrinkSizeService drinkSizeService;

    public DrinkSizeController(DrinkSizeService drinkSizeService) {
        this.drinkSizeService = drinkSizeService;
    }

    @GetMapping
    public List<DrinkSizeResponse> list(
            @RequestParam(required = false) Long drinkId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return drinkSizeService.list(drinkId, activeOnly);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DrinkSizeResponse create(@Valid @RequestBody DrinkSizeRequest request) {
        return drinkSizeService.create(request);
    }

    @PatchMapping("/{id}")
    public DrinkSizeResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDrinkSizeRequest request) {
        return drinkSizeService.update(id, request);
    }
}
