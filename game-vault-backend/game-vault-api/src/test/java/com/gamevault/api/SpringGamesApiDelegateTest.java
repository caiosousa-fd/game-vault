package com.gamevault.api;

import com.gamevault.api.openapi.model.AcquisitionDetails;
import com.gamevault.api.openapi.model.AcquisitionType;
import com.gamevault.api.openapi.model.GameDetails;
import com.gamevault.api.openapi.model.GameFormat;
import com.gamevault.api.openapi.model.GameStatus;
import com.gamevault.api.openapi.model.GameSummaryPage;
import com.gamevault.api.openapi.model.GameUpsertRequest;
import com.gamevault.api.openapi.model.ItemCondition;
import com.gamevault.api.openapi.model.Region;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class SpringGamesApiDelegateTest {

    @InjectMocks
    private SpringGamesApiDelegate delegate;

    @Test
    void shouldReturnLocationOfNewCopy() {
        GameUpsertRequest request = digitalGift();
        ResponseEntity<GameDetails> response = delegate.addGame(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).hasToString("/games/" + response.getBody().getId());
        assertThat(delegate.addGame(request).getBody().getId()).isNotEqualTo(response.getBody().getId());
    }

    @Test
    void shouldReturnNoContentWhenDeletingGame() {
        ResponseEntity<Void> response = delegate.deleteGame(
                UUID.fromString("e89ea45b-904f-44ed-8d1d-5a5d691d348a"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
    }

    @Test
    void shouldReturnNotFoundWhenGettingSingleGame() {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> delegate.getGame(UUID.randomUUID()));
        assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWithEmptyPageWhenGettingGames() {
        ResponseEntity<GameSummaryPage> response = delegate.getGames(
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty()
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    void shouldReturnEmptyContentPageWhenGettingGames() {
        GameSummaryPage page = delegate.getGames(
                Optional.of("zelda"),
                Optional.of(UUID.randomUUID()),
                Optional.of(GameFormat.PHYSICAL),
                Optional.of(GameStatus.COMPLETED),
                Optional.of(Region.PAL),
                Optional.of(ItemCondition.GOOD),
                Optional.of(true),
                Optional.of(true),
                Optional.of(1),
                Optional.of(1),
                Optional.of("title,asc")
        ).getBody();

        assertThat(page).isNotNull();
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getPage()).isEqualTo(1);
        assertThat(page.getSize()).isEqualTo(1);
        assertThat(page.getTotalElements()).isEqualTo(0L);
        assertThat(page.getTotalPages()).isZero();
        assertThat(page.getFirst()).isFalse();
        assertThat(page.getLast()).isTrue();
    }

    private GameUpsertRequest digitalGift() {
        return new GameUpsertRequest()
                .title("Hades")
                .platformId(UUID.fromString("714ef6d3-d26f-4a2f-9013-b9a409370bf5"))
                .format(GameFormat.DIGITAL)
                .status(GameStatus.BACKLOG)
                .region(Region.REGION_FREE)
                .acquisition(new AcquisitionDetails().type(AcquisitionType.GIFTED));
    }

    @Test
    void shouldReplaceEditableFieldsAndKeepIdentity() {
        UUID id = UUID.fromString("e89ea45b-904f-44ed-8d1d-5a5d691d348a");
        GameDetails before = delegate.getGame(id).getBody();
        ResponseEntity<GameDetails> response = delegate.updateGame(id, digitalGift());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        GameDetails game = response.getBody();
        assertThat(game.getId()).isEqualTo(id);
        assertThat(game.getCreatedAt()).isEqualTo(before.getCreatedAt());
        assertThat(game.getTitle()).isEqualTo("Hades");
        assertThat(game.getEdition()).isNull();
        assertThat(game.getCondition()).isNull();
        assertThat(game.getNotes()).isNull();
        assertThat(game.getHasBox()).isFalse();
        assertThat(game.getHasManual()).isFalse();
        assertThat(game.getAcquisition().getPrice()).isNull();
    }
}
