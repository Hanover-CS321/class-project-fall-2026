package edu.hanover.sdp2026.core.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import edu.hanover.sdp2026.core.GameManager;
import edu.hanover.sdp2026.core.Presenter;
import edu.hanover.sdp2026.core.Status;
import edu.hanover.sdp2026.core.useraction.ChooseSquareAction;
import edu.hanover.sdp2026.core.useraction.PromotePawnAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameManagerPromotionTest {
    private static final Location A7 = Location.fromCoordinates(1, 7);
    private static final Location A8 = Location.fromCoordinates(1, 8);

    private Game game;
    private GameManager manager;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.putPiece(A7, PieceType.Pawn, Color.WHITE);
        manager = new GameManager(game);
        manager.setPresenter(mock(Presenter.class));
    }

    private void choose(Location location) {
        manager.handleAction(new ChooseSquareAction(location));
    }

    private void reachPromotion() {
        choose(A7);
        choose(A8);
    }

    @Test
    void pawnOnLastRankWaitsForPromotionChoice() {
        reachPromotion();

        assertEquals(Status.PromotionPending, manager.snapshot().status());
        assertEquals(PieceType.Pawn, game.getPiece(A7).getType());
        assertEquals(Color.WHITE, game.getTurn());
    }

    @Test
    void choosingPieceCompletesPromotion() {
        reachPromotion();
        manager.handleAction(new PromotePawnAction(PieceType.Queen));

        assertEquals(PieceType.Queen, game.getPiece(A8).getType());
        assertEquals(Color.WHITE, game.getPiece(A8).getColor());
        assertNull(game.getPiece(A7));
        assertEquals(Color.BLACK, game.getTurn());
        assertEquals(Status.MoveMade, manager.snapshot().status());
    }

    @Test
    void eachValidPieceTypeIsAccepted() {
        for (PieceType type : new PieceType[] {PieceType.Queen, PieceType.Rook, PieceType.Bishop, PieceType.Knight}) {
            setUp();
            reachPromotion();
            manager.handleAction(new PromotePawnAction(type));
            assertEquals(type, game.getPiece(A8).getType());
        }
    }

    @Test
    void invalidPieceTypeIsRejectedAndPromotionStaysPending() {
        reachPromotion();

        assertThrows(IllegalArgumentException.class, () -> manager.handleAction(new PromotePawnAction(PieceType.King)));
        assertThrows(IllegalArgumentException.class, () -> manager.handleAction(new PromotePawnAction(PieceType.Pawn)));
        assertEquals(Status.PromotionPending, manager.snapshot().status());
        assertEquals(PieceType.Pawn, game.getPiece(A7).getType());
    }

    @Test
    void promotionWithoutPendingMoveThrows() {
        assertThrows(IllegalStateException.class, () -> manager.handleAction(new PromotePawnAction(PieceType.Queen)));
    }

    @Test
    void squareClicksAreIgnoredWhilePromotionPending() {
        reachPromotion();
        choose(Location.fromCoordinates(5, 5));

        assertEquals(Status.PromotionPending, manager.snapshot().status());
        assertEquals(PieceType.Pawn, game.getPiece(A7).getType());
    }

    @Test
    void promotionByCaptureWorks() {
        game.putPiece(Location.fromCoordinates(2, 8), PieceType.Rook, Color.BLACK);
        choose(A7);
        choose(Location.fromCoordinates(2, 8));
        manager.handleAction(new PromotePawnAction(PieceType.Knight));

        assertEquals(
                PieceType.Knight, game.getPiece(Location.fromCoordinates(2, 8)).getType());
        assertEquals(Color.WHITE, game.getPiece(Location.fromCoordinates(2, 8)).getColor());
    }

    @Test
    void blackPawnPromotesOnRankOne() {
        Game g = new Game();
        g.setTurn(Color.BLACK);
        Location a2 = Location.fromCoordinates(1, 2);
        Location a1 = Location.fromCoordinates(1, 1);
        g.putPiece(a2, PieceType.Pawn, Color.BLACK);
        GameManager m = new GameManager(g);
        m.setPresenter(mock(Presenter.class));

        m.handleAction(new ChooseSquareAction(a2));
        m.handleAction(new ChooseSquareAction(a1));
        assertEquals(Status.PromotionPending, m.snapshot().status());

        m.handleAction(new PromotePawnAction(PieceType.Rook));
        assertEquals(PieceType.Rook, g.getPiece(a1).getType());
        assertEquals(Color.WHITE, g.getTurn());
    }
}
