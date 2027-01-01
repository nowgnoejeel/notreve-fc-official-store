package com.notrevefc.store.catalog.web;

import java.util.List;

import com.notrevefc.store.catalog.application.CategoryService;
import com.notrevefc.store.catalog.domain.Category;
import com.notrevefc.store.catalog.domain.CategoryGroup;
import com.notrevefc.store.catalog.domain.ProductType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/categories")
class CategoryAdminController {

    private final CategoryService categoryService;

    CategoryAdminController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    List<AdminCategoryResponse> list() {
        return categoryService.list().stream().map(AdminCategoryResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AdminCategoryResponse add(@Valid @RequestBody CategoryAddRequest request) {
        return AdminCategoryResponse.from(
                categoryService.add(request.group(), request.name(), request.productType()));
    }

    @PutMapping("/{id}")
    AdminCategoryResponse change(@PathVariable long id, @Valid @RequestBody CategoryChangeRequest request) {
        return AdminCategoryResponse.from(categoryService.change(id, request.group(), request.name()));
    }

    @PutMapping("/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeOrder(@Valid @RequestBody CategoryOrderRequest request) {
        categoryService.changeOrder(request.group(), request.categoryIds());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        categoryService.delete(id);
    }

    record CategoryAddRequest(
            @NotNull(message = "Please choose a group.")
            CategoryGroup group,

            @NotBlank(message = "Please enter a name.")
            @Size(max = 50, message = "Name must be 50 characters or fewer.")
            String name,

            @NotNull(message = "Please choose a product type.")
            ProductType productType) {

        CategoryAddRequest {
            name = strip(name);
        }
    }

    record CategoryChangeRequest(
            @NotNull(message = "Please choose a group.")
            CategoryGroup group,

            @NotBlank(message = "Please enter a name.")
            @Size(max = 50, message = "Name must be 50 characters or fewer.")
            String name) {

        CategoryChangeRequest {
            name = strip(name);
        }
    }

    record CategoryOrderRequest(
            @NotNull(message = "Please choose a group.")
            CategoryGroup group,

            @NotNull(message = "Please provide the category order.")
            List<@NotNull(message = "Please check the categories.") Long> categoryIds) {
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    record AdminCategoryResponse(long id, CategoryGroup group, String name, ProductType productType) {

        static AdminCategoryResponse from(Category category) {
            return new AdminCategoryResponse(category.getId(), category.getGroup(), category.getName(),
                    category.getProductType());
        }
    }
}
