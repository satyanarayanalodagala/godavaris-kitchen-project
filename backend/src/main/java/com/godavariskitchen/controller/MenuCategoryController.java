
package com.godavariskitchen.controller;

import com.godavariskitchen.enums.MenuCategory;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/menu-categories")
public class MenuCategoryController {

    @GetMapping
    public List<MenuCategory> getAllCategories() {
        return Arrays.asList(MenuCategory.values());
    }
}
