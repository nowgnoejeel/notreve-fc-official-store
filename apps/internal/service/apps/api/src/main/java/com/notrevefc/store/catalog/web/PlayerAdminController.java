package com.notrevefc.store.catalog.web;

import java.util.List;

import com.notrevefc.store.catalog.application.PlayerService;
import com.notrevefc.store.catalog.domain.Player;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
            "Name must start with a capital letter and use up to 20 capital letters, spaces, hyphens or apostrophes.";

    private final PlayerService playerService;

    PlayerAdminController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping
    List<PlayerResponse> list() {
        return playerService.list().stream().map(PlayerResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PlayerResponse add(@Valid @RequestBody PlayerAddRequest request) {
        return PlayerResponse.from(playerService.add(request.name(), request.number()));
    }

    @PutMapping("/{id}")
    PlayerResponse change(@PathVariable long id, @Valid @RequestBody PlayerChangeRequest request) {
        return PlayerResponse.from(playerService.change(id, request.name(), request.number()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        playerService.delete(id);
    }

    record PlayerAddRequest(
            @NotNull(message = "Please enter a name.")
            @Pattern(regexp = NAME_FORMAT, message = NAME_MESSAGE)
            String name,

            @NotNull(message = "Please enter a number.")
            @Min(value = 1, message = "Number must be at least 1.")
            @Max(value = 99, message = "Number must be 99 or less.")
            Integer number) {

        PlayerAddRequest {
            name = strip(name);
        }
    }

    record PlayerChangeRequest(
            @NotNull(message = "Please enter a name.")
            @Pattern(regexp = NAME_FORMAT, message = NAME_MESSAGE)
            String name,

            @NotNull(message = "Please enter a number.")
            @Min(value = 1, message = "Number must be at least 1.")
            @Max(value = 99, message = "Number must be 99 or less.")
            Integer number) {

        PlayerChangeRequest {
            name = strip(name);
        }
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    record PlayerResponse(long id, String name, int number) {

        private static PlayerResponse from(Player player) {
            return new PlayerResponse(player.getId(), player.getName(), player.getNumber());
        }
    }
}
