package edu.hanover.sdp2026.core.game;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import edu.hanover.sdp2026.core.BoardView;
import edu.hanover.sdp2026.core.GameManager;
import edu.hanover.sdp2026.core.Presenter;
import edu.hanover.sdp2026.core.Status;
import edu.hanover.sdp2026.core.useraction.ChooseSquareAction;
import edu.hanover.sdp2026.core.useraction.NewGameAction;
import edu.hanover.sdp2026.core.useraction.PromotePawnAction;
import edu.hanover.sdp2026.core.useraction.ResignAction;
import edu.hanover.sdp2026.core.useraction.UndoAction;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class GameManagerMoveTest {
    private Game game;
    private GameManager manager;
    private Presenter presenter;

    @BeforeEach
    void setUp() {
        game = Game.createDefaultGame();
        manager = new GameManager(game);
        presenter = mock(Presenter.class);
        manager.setPresenter(presenter);
    }

    private void choose(String square) {
        manager.handleAction(new ChooseSquareAction(Location.fromString(square)));
    }

    private boolean occupied(BoardView view, String square) {
        Location loc = Location.fromString(square);
        return view.pieces().stream().map(LocatedPiece::location).anyMatch(loc::equals);
    }

    private List<Location> destinations(BoardView view) {
        return view.possibleMoves().stream().map(Move::getTo).toList();
    }

    // Snapshot and Selection Statuses Tests

    @Test
    void initialSnapshotIsIdleWithAllPiecesAndWhiteToMove() {
        BoardView view = manager.snapshot();

        assertEquals(32, view.pieces().size());
        assertEquals(Status.Idle, view.status());
        assertEquals(Color.WHITE, view.turn());
        assertNull(view.selected());
        assertTrue(view.possibleMoves().isEmpty());
    }

    @Test
    void selectingEmptySquareWithNothingSelectedReportsEmptySquare() {
        choose("d4");

        BoardView view = manager.snapshot();
        assertEquals(Status.EmptySquare, view.status());
        assertNull(view.selected());
    }

    @Test
    void selectingOpponentPieceWithNothingSelectedReportsOpponentPiece() {
        choose("d7");

        BoardView view = manager.snapshot();
        assertEquals(Status.OpponentPiece, view.status());
        assertNull(view.selected());
    }

    @Test
    void failedSelectionOnEmptySquareClearsSelectionWithEmptyStatus() {
        choose("d2");
        choose("d5");

        BoardView view = manager.snapshot();
        assertEquals(Status.EmptySquare, view.status());
        assertNull(view.selected());
        assertTrue(view.possibleMoves().isEmpty());
    }

    @Test
    void failedSelectionOnOpponentPieceClearsSelectionWithOpponentStatus() {
        choose("d2");
        choose("d7");

        BoardView view = manager.snapshot();
        assertEquals(Status.OpponentPiece, view.status());
        assertNull(view.selected());
        assertTrue(view.possibleMoves().isEmpty());
    }

    @Test
    void clickingOriginAgainDeselects() {
        choose("d2");
        choose("d2");

        BoardView view = manager.snapshot();
        assertEquals(Status.Deselected, view.status());
        assertNull(view.selected());
        assertTrue(view.possibleMoves().isEmpty());
    }

    @Test
    void selectingKnightOffersTwoDestinations() {
        choose("b1");

        BoardView view = manager.snapshot();
        assertEquals(Status.Selected, view.status());
        assertEquals(2, view.possibleMoves().size());
        assertTrue(destinations(view).contains(Location.fromString("a3")));
        assertTrue(destinations(view).contains(Location.fromString("c3")));
    }

    @Test
    void selectingBlockedQueenReportsNoMoves() {
        choose("d1");

        BoardView view = manager.snapshot();
        assertEquals(Status.NoMoves, view.status());
        assertEquals(Location.fromString("d1"), view.selected());
    }

    // Moves, Turns and Captures

    @Test
    void clickingLegalDestinationMovesPieceAndPassesTurn() {
        choose("d2");
        choose("d4");

        BoardView view = manager.snapshot();
        assertEquals(Status.MoveMade, view.status());
        assertEquals(Color.BLACK, view.turn());
        assertNull(view.selected());
        assertEquals(32, view.pieces().size());
        assertTrue(occupied(view, "d4"));
        assertFalse(occupied(view, "d2"));
    }

    @Test
    void movingRendersOncePerClick() {
        choose("d2");
        choose("d4");

        ArgumentCaptor<BoardView> captor = ArgumentCaptor.forClass(BoardView.class);
        verify(presenter, times(2)).render(captor.capture());

        List<BoardView> views = captor.getAllValues();
        assertEquals(Status.Selected, views.get(0).status());
        assertEquals(Status.MoveMade, views.get(1).status());
    }

    @Test
    void afterWhiteMovesOnlyBlackPiecesCanBeSelected() {
        choose("d2");
        choose("d4");

        choose("d4");
        assertEquals(Status.OpponentPiece, manager.snapshot().status());
        assertNull(manager.snapshot().selected());

        choose("d7");
        assertEquals(Status.Selected, manager.snapshot().status());
    }

    @Test
    void capturingRemovesOpponentPiece() {
        Game custom = new Game();
        custom.putPiece(Location.fromString("e4"), PieceType.Pawn, Color.WHITE);
        custom.putPiece(Location.fromString("d5"), PieceType.Pawn, Color.BLACK);
        GameManager captureManager = new GameManager(custom);
        captureManager.setPresenter(presenter);

        captureManager.handleAction(new ChooseSquareAction(Location.fromString("e4")));
        assertTrue(destinations(captureManager.snapshot()).contains(Location.fromString("d5")));

        captureManager.handleAction(new ChooseSquareAction(Location.fromString("d5")));

        BoardView view = captureManager.snapshot();
        assertEquals(1, view.pieces().size());
        assertTrue(occupied(view, "d5"));
        assertFalse(occupied(view, "e4"));
        assertEquals(Color.WHITE, view.pieces().iterator().next().piece().getColor());
    }

    // Unimplemented Actions

    @Test
    void unimplementedActionsThrowUnsupportedOperation() {
        assertThrows(UnsupportedOperationException.class, () -> manager.handleAction(new UndoAction()));
        assertThrows(UnsupportedOperationException.class, () -> manager.handleAction(new NewGameAction()));
        assertThrows(UnsupportedOperationException.class, () -> manager.handleAction(new ResignAction()));
        assertThrows(
                UnsupportedOperationException.class,
                () -> manager.handleAction(new PromotePawnAction(PieceType.Queen)));
    }
}
