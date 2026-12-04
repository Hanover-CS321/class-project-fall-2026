package edu.hanover.sdp2026.core;

import edu.hanover.sdp2026.core.game.Game;
import edu.hanover.sdp2026.core.game.Location;
import edu.hanover.sdp2026.core.game.Move;
import edu.hanover.sdp2026.core.game.PieceType;
import edu.hanover.sdp2026.core.useraction.ChooseSquareAction;
import edu.hanover.sdp2026.core.useraction.NewGameAction;
import edu.hanover.sdp2026.core.useraction.PromotePawnAction;
import edu.hanover.sdp2026.core.useraction.ResignAction;
import edu.hanover.sdp2026.core.useraction.UndoAction;
import edu.hanover.sdp2026.core.useraction.UserAction;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class GameManager implements Interactor {
    private static final Set<PieceType> PROMOTION_TYPES =
            EnumSet.of(PieceType.Queen, PieceType.Rook, PieceType.Bishop, PieceType.Knight);
    Presenter presenter;

    private final Game game;
    private Location selectedLocation;
    private List<Move> possibleMoves = List.of();
    private Status status = Status.Idle;
    private Move pendingPromotion;

    public GameManager() {
        this(Game.createDefaultGame());
    }

    public GameManager(Game game) {
        this.game = Objects.requireNonNull(game);
    }

    public void setPresenter(Presenter presenter) {
        this.presenter = presenter;
    }

    @Override
    public BoardView snapshot() {
        return new BoardView(
                Set.copyOf(game.getBoard().getLocatedPieces()),
                selectedLocation,
                List.copyOf(possibleMoves),
                game.getTurn(),
                status);
    }

    @Override
    public void start() {
        if (presenter == null) {
            throw new IllegalStateException("A presenter must be set before starting.");
        }
        presenter.start();
    }

    @Override
    public void handleAction(UserAction action) {
        if (action instanceof ChooseSquareAction) {
            handleChooseSquare((ChooseSquareAction) action);
        } else if (action instanceof PromotePawnAction) {
            handlePromotePawn((PromotePawnAction) action);
        } else if (action instanceof UndoAction) {
            handleUndo((UndoAction) action);
        } else if (action instanceof NewGameAction) {
            handleNewGame((NewGameAction) action);
        } else if (action instanceof ResignAction) {
            handleResign((ResignAction) action);
        } else {
            throw new IllegalArgumentException("Unsupported action: " + action);
        }
    }

    private void handleChooseSquare(ChooseSquareAction action) {
        if (presenter == null) {
            throw new IllegalStateException("A presenter must be set before selecting a square.");
        }

        // While a promotion is pending, square clicks are ignored
        if (pendingPromotion != null) {
            presenter.render(snapshot());
            return;
        }

        Location location = action.location;

        // Second click: is this a legal destination of the current selection?
        Move move = findMoveTo(location);
        if (move != null) {
            if (game.isPromotion(move)) {
                pendingPromotion = move;
                status = Status.PromotionPending;
                presenter.render(snapshot());
                return;
            }
            game.makeMove(move);
            clearSelection(Status.MoveMade);
            return;
        }

        // Clicking the origin again deselects.
        if (location.equals(selectedLocation)) {
            clearSelection(Status.Deselected);
            return;
        }

        // Otherwise try to select this square as a new origin.
        List<Move> moves = game.computeValidMoves(location);
        if (moves == null) {
            clearSelection(game.getPiece(location) == null ? Status.EmptySquare : Status.OpponentPiece);
            return;
        }

        selectedLocation = location;
        possibleMoves = moves;
        status = moves.isEmpty() ? Status.NoMoves : Status.Selected;
        presenter.render(snapshot());
    }

    private void clearSelection(Status newStatus) {
        selectedLocation = null;
        possibleMoves = List.of();
        status = newStatus;
        presenter.render(snapshot());
    }

    private Move findMoveTo(Location destination) {
        for (Move move : possibleMoves) {
            if (move.getTo().equals(destination)) return move;
        }
        return null;
    }

    private void handlePromotePawn(PromotePawnAction action) {
        if (presenter == null) {
            throw new IllegalStateException("A presenter must be set before promoting a pawn.");
        }
        if (pendingPromotion == null) {
            throw new IllegalStateException("No promotion is pending.");
        }
        if (!PROMOTION_TYPES.contains(action.pieceType)) {
            throw new IllegalArgumentException("Cannot promote to " + action.pieceType);
        }
        Move move = pendingPromotion;
        pendingPromotion = null;
        game.makeMove(move, action.pieceType);
        clearSelection(Status.MoveMade);
    }

    private void handleUndo(UndoAction action) {
        throw new UnsupportedOperationException("Undo processing not yet implemented.");
    }

    private void handleNewGame(NewGameAction action) {
        throw new UnsupportedOperationException("NewGame processing not yet implemented.");
    }

    private void handleResign(ResignAction action) {
        throw new UnsupportedOperationException("Resign processing not yet implemented.");
    }
}
