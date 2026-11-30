package edu.hanover.sdp2026.tui;

import com.googlecode.lanterna.TerminalPosition;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import edu.hanover.sdp2026.core.BoardView;
import edu.hanover.sdp2026.core.game.Color;
import edu.hanover.sdp2026.core.game.LocatedPiece;
import edu.hanover.sdp2026.core.game.Location;
import edu.hanover.sdp2026.core.game.Move;
import edu.hanover.sdp2026.core.game.Piece;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class BoardRenderer {
    private static final TextColor LIGHT_SQUARE = TextColor.Factory.fromString("#f0d9b5"); // cream
    private static final TextColor DARK_SQUARE = TextColor.Factory.fromString("#b58863"); // brown
    private static final TextColor WHITE_PIECE = TextColor.Factory.fromString("#ffffff");
    private static final TextColor BLACK_PIECE = TextColor.Factory.fromString("#1a1a1a");
    private static final TextColor SELECTED = TextColor.Factory.fromString("#f6f669"); // yellow
    private static final TextColor LEGAL_MOVE = TextColor.Factory.fromString("#6b8e23"); // olive

    private Location selectedLocation;
    private Map<Location, Piece> pieces = Map.of();

    private final Set<Location> possibleDestinations = new HashSet<>();

    void drawBoard(TextGraphics tg, BoardGeometry geometry, BoardView view) {
        this.selectedLocation = view.selected();

        possibleDestinations.clear();
        for (Move move : view.possibleMoves()) {
            possibleDestinations.add(move.getTo());
        }

        Map<Location, Piece> snapshot = new HashMap<>();
        for (LocatedPiece located : view.pieces()) {
            snapshot.put(located.location(), located.piece());
        }
        this.pieces = snapshot;

        drawLabels(tg, geometry);
        clearBoard(tg, geometry);
        drawPieces(tg, geometry);
    }

    void clearBoard(TextGraphics tg, BoardGeometry geometry) {
        for (int i = 1; i <= 8; i++) {
            for (int j = 1; j <= 8; j++) {
                clearSquare(tg, Location.fromCoordinates(i, j), geometry);
            }
        }
    }

    void clearSquare(TextGraphics tg, Location loc, BoardGeometry geometry) {
        TextColor bgColor = getSquareColor(loc);
        TerminalPosition topLeft = geometry.topLeftOf(loc);
        tg.setBackgroundColor(bgColor)
                .setForegroundColor(LIGHT_SQUARE)
                .fillRectangle(topLeft, geometry.getSquareSize(), ' ');
    }

    void drawLabels(TextGraphics tg, BoardGeometry geometry) {
        for (int i = 1; i <= 8; i++) {
            tg.putString(geometry.labelForRow(i), String.valueOf(i));
        }
        for (int i = 1; i <= 8; i++) {
            tg.putString(geometry.labelForCol(i), String.valueOf((char) ('a' + i - 1)));
        }
    }

    void drawPieces(TextGraphics tg, BoardGeometry geometry) {
        for (int col = 1; col <= 8; col++) {
            for (int row = 1; row <= 8; row++) {
                Location loc = Location.fromCoordinates(col, row);

                Piece piece = pieces.get(loc);

                if (piece != null) {
                    drawPiece(tg, geometry, piece, loc);
                }
            }
        }
    }

    void drawPiece(TextGraphics tg, BoardGeometry geometry, Piece piece, Location location) {
        TextColor pieceColor = getPieceColor(piece);
        TextColor squareColor = getSquareColor(location);
        String pieceString = getPieceString(piece);
        tg.setBackgroundColor(squareColor)
                .setForegroundColor(pieceColor)
                .putString(geometry.centerOf(location), pieceString);
    }

    private TextColor getPieceColor(Piece piece) {
        return piece.getColor().equals(Color.WHITE) ? WHITE_PIECE : BLACK_PIECE;
    }

    private TextColor getSquareColor(Location loc) {
        if (loc.equals(selectedLocation)) return SELECTED;

        if (possibleDestinations.contains(loc)) return LEGAL_MOVE;

        return (loc.col() + loc.row()) % 2 == 0 ? DARK_SQUARE : LIGHT_SQUARE;
    }

    public static String getPieceString(Piece piece) {
        return switch (piece.getType()) {
            case Pawn -> "♟";
            case Rook -> "♜";
            case Knight -> "♞";
            case Bishop -> "♝";
            case Queen -> "♛";
            case King -> "♚";
        };
    }
}
