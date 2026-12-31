package com.notrevefc.store.catalog.web;

import java.util.List;

import com.notrevefc.store.catalog.application.BadgeService;
import com.notrevefc.store.catalog.domain.Badge;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
@RequestMapping("/api/admin/badges")
class BadgeAdminController {

    private final BadgeService badgeService;

    BadgeAdminController(BadgeService badgeService) {
        this.badgeService = badgeService;
    }

    @GetMapping
    List<BadgeResponse> list() {
        return badgeService.list().stream().map(BadgeResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BadgeResponse add(@Valid @RequestBody BadgeAddRequest request) {
        return BadgeResponse.from(badgeService.add(request.name(), request.price()));
    }

    @PutMapping("/{id}")
    BadgeResponse change(@PathVariable long id, @Valid @RequestBody BadgeChangeRequest request) {
        return BadgeResponse.from(badgeService.change(id, request.name(), request.price()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        badgeService.delete(id);
    }

    record BadgeAddRequest(
            @NotBlank(message = "Please enter a name.")
            @Size(max = 50, message = "Name must be 50 characters or fewer.")
            String name,

            @NotNull(message = "Please enter a price.")
            @Min(value = 1, message = "Price must be at least 1p.")
            @Max(value = 10_000, message = "Price must be £100 or less.")
            Integer price) {

        BadgeAddRequest {
            name = strip(name);
        }
    }

    record BadgeChangeRequest(
            @NotBlank(message = "Please enter a name.")
            @Size(max = 50, message = "Name must be 50 characters or fewer.")
            String name,

            @NotNull(message = "Please enter a price.")
            @Min(value = 1, message = "Price must be at least 1p.")
            @Max(value = 10_000, message = "Price must be £100 or less.")
            Integer price) {

        BadgeChangeRequest {
            name = strip(name);
        }
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    record BadgeResponse(long id, String name, int price) {

        private static BadgeResponse from(Badge badge) {
            return new BadgeResponse(badge.getId(), badge.getName(), badge.getPrice());
        }
    }
}
