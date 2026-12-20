package com.gamevault.api;

import com.gamevault.api.openapi.GamesApiDelegate;
import com.gamevault.api.openapi.model.AcquisitionDetails;
import com.gamevault.api.openapi.model.AcquisitionType;
import com.gamevault.api.openapi.model.GameDetails;
import com.gamevault.api.openapi.model.GameFormat;
import com.gamevault.api.openapi.model.GameStatus;
import com.gamevault.api.openapi.model.GameSummaryPage;
import com.gamevault.api.openapi.model.GameUpsertRequest;
import com.gamevault.api.openapi.model.ItemCondition;
import com.gamevault.api.openapi.model.Money;
import com.gamevault.api.openapi.model.PlatformSummary;
import com.gamevault.api.openapi.model.Region;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

/**
 * Mocked {@link GamesApiDelegate} implementation.
 *
 * <p>Returns static sample data that mirrors the examples in the OpenAPI
 * specification so the API can be exercised end-to-end before a real
 * persistence layer exists.</p>
 */
@Service
public class SpringGamesApiDelegate implements GamesApiDelegate {
    private static final UUID SAMPLE_ID = UUID.fromString("e89ea45b-904f-44ed-8d1d-5a5d691d348a");
    private static final int DEFAULT_PAGE_SIZE = 20;

    @Override
    public ResponseEntity<GameDetails> addGame(GameUpsertRequest request) {
        GameDetails game = toDetails(UUID.randomUUID(), request, OffsetDateTime.now());
        return ResponseEntity.created(URI.create("/games/" + game.getId())).body(game);
    }

    private GameDetails toDetails(UUID id, GameUpsertRequest request, OffsetDateTime createdAt) {
        GameRequestValidator.validate(request);
        return new GameDetails()
                .id(id)
                .title(request.getTitle())
                .platform(samplePlatform(request.getPlatformId()))
                .region(request.getRegion())
                .edition(request.getEdition())
                .format(request.getFormat())
                .condition(request.getCondition())
                .hasBox(Boolean.TRUE.equals(request.getHasBox()))
                .hasManual(Boolean.TRUE.equals(request.getHasManual()))
                .status(request.getStatus())
                .acquisition(request.getAcquisition())
                .coverUrl(request.getCoverUrl())
                .notes(request.getNotes())
                .createdAt(createdAt)
                .updatedAt(OffsetDateTime.now());
    }

    private PlatformSummary samplePlatform(UUID id) {
        String name = switch (id.toString()) {
            case "a32c65c0-6459-4a87-9640-2ea9bbbc26ac" -> "PlayStation 3";
            case "714ef6d3-d26f-4a2f-9013-b9a409370bf5" -> "Nintendo Switch";
            default -> throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "No platform exists with the supplied identifier.");
        };
        return new PlatformSummary().id(id).name(name);
    }

    @Override
    public ResponseEntity<Void> deleteGame(UUID id) {
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<GameDetails> getGame(UUID id) {
        if (!SAMPLE_ID.equals(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No game exists with the supplied identifier.");
        }
        return ResponseEntity.ok(new GameDetails()
                .id(id)
                .title("LittleBigPlanet")
                .platform(samplePlatform(UUID.fromString("a32c65c0-6459-4a87-9640-2ea9bbbc26ac")))
                .edition("Standard")
                .region(Region.PAL)
                .format(GameFormat.PHYSICAL)
                .condition(ItemCondition.VERY_GOOD)
                .hasBox(true)
                .hasManual(true)
                .status(GameStatus.COMPLETED)
                .acquisition(new AcquisitionDetails()
                        .type(AcquisitionType.PURCHASED)
                        .acquiredAt(LocalDate.parse("2026-07-18"))
                        .price(new Money().amount(new BigDecimal("8.50")).currency("EUR")))
                .coverUrl("https://example.com/covers/littlebigplanet.jpg")
                .notes("Portuguese cover")
                .createdAt(OffsetDateTime.parse("2026-08-22T10:15:30Z"))
                .updatedAt(OffsetDateTime.parse("2026-08-22T10:15:30Z")));
    }

    @Override
    public ResponseEntity<GameSummaryPage> getGames(
            Optional<String> query,
            Optional<UUID> platformId,
            Optional<GameFormat> format,
            Optional<GameStatus> status,
            Optional<Region> region,
            Optional<ItemCondition> condition,
            Optional<Boolean> hasBox,
            Optional<Boolean> hasManual,
            Optional<Integer> page,
            Optional<Integer> size,
            Optional<String> sort
    ) {
        GameSummaryPage response = new GameSummaryPage()
                .content(Collections.emptyList())
                .page(page.orElse(0))
                .size(size.orElse(DEFAULT_PAGE_SIZE))
                .totalElements(0L)
                .totalPages(0)
                .first(page.orElse(0) == 0)
                .last(true);
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<GameDetails> updateGame(UUID id, GameUpsertRequest gameUpsertRequest) {
        GameDetails game = new GameDetails()
                .id(id)
                .title("The Legend of Zelda: Ocarina of Time")
                .platform(new PlatformSummary()
                        .id(UUID.fromString("11111111-1111-1111-1111-111111111111"))
                        .name("Nintendo 64"))
                .edition("Player's Choice")
                .region(Region.PAL)
                .format(GameFormat.PHYSICAL)
                .condition(ItemCondition.GOOD)
                .hasBox(true)
                .hasManual(true)
                .status(GameStatus.COMPLETED)
                .acquisition(new AcquisitionDetails()
                        .type(AcquisitionType.PURCHASED)
                        .acquiredAt(LocalDate.parse("2001-03-15"))
                        .price(new Money().amount(new BigDecimal("29.99")).currency("EUR")))
                .coverUrl("https://example.com/covers/zelda-oot.jpg")
                .notes("Complete in box, cartridge in excellent working order.")
                .createdAt(OffsetDateTime.parse("2024-01-23T04:56:07Z"))
                .updatedAt(OffsetDateTime.parse("2024-01-23T04:56:07Z"));
        return ResponseEntity.ok(game);
    }
}
