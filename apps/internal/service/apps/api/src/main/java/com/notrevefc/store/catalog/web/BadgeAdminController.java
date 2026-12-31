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
            @NotBlank(message = "이름을 입력해 주세요.")
            @Size(max = 50, message = "이름은 50자 이내로 입력해 주세요.")
            String name,

            @NotNull(message = "금액을 입력해 주세요.")
            @Min(value = 1, message = "금액은 1펜스 이상으로 입력해 주세요.")
            @Max(value = 10_000, message = "금액은 10000펜스 이하로 입력해 주세요.")
            Integer price) {

        BadgeAddRequest {
            name = strip(name);
        }
    }

    record BadgeChangeRequest(
            @NotBlank(message = "이름을 입력해 주세요.")
            @Size(max = 50, message = "이름은 50자 이내로 입력해 주세요.")
            String name,

            @NotNull(message = "금액을 입력해 주세요.")
            @Min(value = 1, message = "금액은 1펜스 이상으로 입력해 주세요.")
            @Max(value = 10_000, message = "금액은 10000펜스 이하로 입력해 주세요.")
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
