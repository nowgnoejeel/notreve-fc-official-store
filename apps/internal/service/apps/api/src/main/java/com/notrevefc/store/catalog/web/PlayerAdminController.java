package com.notrevefc.store.catalog.web;

import java.util.List;

import com.notrevefc.store.catalog.application.PlayerService;
import com.notrevefc.store.catalog.domain.Player;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springdoc.core.annotations.ParameterObject;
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
@RequestMapping("/api/admin/players")
class PlayerAdminController {

    private static final String NAME_FORMAT = "[A-Z][A-Z '-]{0,19}";
    private static final String NAME_MESSAGE =
            "이름은 영문 대문자로 시작하고 영문 대문자, 공백, 하이픈, 아포스트로피로 20자 이내로 입력해 주세요.";

    private final PlayerService playerService;

    PlayerAdminController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping
    List<PlayerResponse> list(@ParameterObject @Valid SeasonQuery query) {
        return playerService.list(query.season()).stream().map(PlayerResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PlayerResponse add(@Valid @RequestBody AddRequest request) {
        return PlayerResponse.from(playerService.add(request.season(), request.name(), request.number()));
    }

    @PutMapping("/{id}")
    PlayerResponse change(@PathVariable long id, @Valid @RequestBody ChangeRequest request) {
        return PlayerResponse.from(playerService.change(id, request.name(), request.number()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        playerService.delete(id);
    }

    record AddRequest(
            @NotNull(message = "시즌을 입력해 주세요.")
            @Season
            String season,

            @NotNull(message = "이름을 입력해 주세요.")
            @Pattern(regexp = NAME_FORMAT, message = NAME_MESSAGE)
            String name,

            @NotNull(message = "번호를 입력해 주세요.")
            @Min(value = 1, message = "번호는 1 이상으로 입력해 주세요.")
            @Max(value = 99, message = "번호는 99 이하로 입력해 주세요.")
            Integer number) {

        AddRequest {
            name = strip(name);
        }
    }

    record ChangeRequest(
            @NotNull(message = "이름을 입력해 주세요.")
            @Pattern(regexp = NAME_FORMAT, message = NAME_MESSAGE)
            String name,

            @NotNull(message = "번호를 입력해 주세요.")
            @Min(value = 1, message = "번호는 1 이상으로 입력해 주세요.")
            @Max(value = 99, message = "번호는 99 이하로 입력해 주세요.")
            Integer number) {

        ChangeRequest {
            name = strip(name);
        }
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    record PlayerResponse(long id, String season, String name, int number) {

        private static PlayerResponse from(Player player) {
            return new PlayerResponse(player.getId(), player.getSeason(), player.getName(), player.getNumber());
        }
    }
}
