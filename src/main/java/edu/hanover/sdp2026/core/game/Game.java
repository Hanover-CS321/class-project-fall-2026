package edu.hanover.sdp2026.core.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Game {
    private final Board gameBoard = new Board();
    private Color turn = Color.WHITE;

    public Game() {}

    public static Game createDefaultGame() {
        Game game = new Game();
        game.setupInitialBoard();
        return game;
    }

    public List<Move> computeValidMoves(Location location) {
        return computeValidMoves(gameBoard, location);
    }

    private List<Move> computeValidMoves(Board board, Location location) {
        if (getPiece(location) == null) return null;
        if (!isColorTurnOf(getPiece(location))) return null;

        ArrayList<Move> originalList = new ArrayList<>(computeMoves(board, location));
        ArrayList<Move> finalList = new ArrayList<>();
        for (Move currentMove : originalList) {
            Board testBoard = board.boardFrom(currentMove);
            if (!isKingInCheck(testBoard, currentMove.getPiece().getColor())) finalList.add(currentMove);
        }
        return finalList;
    }

    public List<Move> computeMoves(Location location) {
        return computeMoves(gameBoard, location);
    }

    public List<Move> computeMoves(Board board, Location location) {
        Piece piece = board.getPiece(location);

        if (piece == null) return null;

        return switch (piece.getType()) {
            case Pawn -> computePawnMoves(board, location, piece);
            case Rook -> computeRookMoves(board, location, piece);
            case Knight -> computeKnightMoves(board, location, piece);
            case Bishop -> computeBishopMoves(board, location, piece);
            case Queen -> computeQueenMoves(board, location, piece);
            case King -> computeKingMoves(board, location, piece);
            default -> throw new RuntimeException("no valid PieceType");
        };
    }

    public void makeMove(Move move) {
        // check for king moves over one space, means castled
        if (move.getPiece().getType() == PieceType.King && Math.abs(getDistance(move)) > 1) {
            moveCastleRook(move);
        }
        // normal move
        gameBoard.makeMove(move);
        switchTurn();
    }

    public void makeMove(Move move, PieceType promoteTo) {
        gameBoard.makeMove(move, promoteTo);
        switchTurn();
    }

    public boolean isPromotion(Move move) {
        if (move.getPiece().getType() != PieceType.Pawn) return false;
        String square = move.getTo().getStringEquivalent();
        char rank = square.charAt(square.length() - 1);
        return rank == (move.getPiece().getColor() == Color.WHITE ? '8' : '1');
    }

    private void switchTurn() {
        turn = turn == Color.WHITE ? Color.BLACK : Color.WHITE;
    }

    public Color getTurn() {
        return turn;
    }

    public void setTurn(Color turn) {
        this.turn = turn;
    }

    public boolean hasMoved(Piece piece) {
        return gameBoard.hasMoved(piece);
    }

    public void setHasMoved(Piece piece, boolean movedState) {
        gameBoard.setHasMoved(piece, movedState);
    }

    public Piece getPiece(Location location) {
        return gameBoard.getPiece(location);
    }

    void putPiece(Location location, PieceType type, Color color) {
        gameBoard.putPiece(location, type, color);
    }

    public Board getBoard() {
        return gameBoard;
    }

    private void setupInitialBoard() {
        PieceType[] backRow = {
            PieceType.Rook,
            PieceType.Knight,
            PieceType.Bishop,
            PieceType.Queen,
            PieceType.King,
            PieceType.Bishop,
            PieceType.Knight,
            PieceType.Rook
        };

        for (int col = 1; col <= 8; col++) {
            gameBoard.putPiece(Location.fromCoordinates(col, 1), backRow[col - 1], Color.WHITE);

            gameBoard.putPiece(Location.fromCoordinates(col, 2), PieceType.Pawn, Color.WHITE);

            gameBoard.putPiece(Location.fromCoordinates(col, 7), PieceType.Pawn, Color.BLACK);

            gameBoard.putPiece(Location.fromCoordinates(col, 8), backRow[col - 1], Color.BLACK);
        }
    }

    private boolean isColorTurnOf(Piece piece) {
        return piece.getColor() == turn;
    }

    private List<Move> computePawnMoves(Board board, Location location, Piece piece) {
        ArrayList<Move> moves = new ArrayList<Move>();

        Location.Shift rowChange = new Location.Shift(0, piece.getColor() == Color.WHITE ? 1 : -1);

        // capture logic
        location
                .getValidDestinations(
                        List.of(rowChange.add(new Location.Shift(-1, 0)), rowChange.add(new Location.Shift(1, 0))))
                .stream()
                .filter(l -> locationOccupiedByOpponentOf(board, piece, l))
                .map(l -> new Move(piece, location, l))
                .forEach(moves::add);

        // forward one space logic
        Optional<Location> forwardSpaceCheck =
                location.shift(rowChange).filter(next -> locationNotOccupied(board, next));
        forwardSpaceCheck.ifPresent(l -> moves.add(new Move(piece, location, l)));

        // forward two spaces logic
        forwardSpaceCheck
                .filter(next -> !board.hasMoved(piece))
                .flatMap(next -> location.shift(rowChange.add(rowChange)))
                .filter(next -> locationNotOccupied(board, next))
                .ifPresent(next -> moves.add(new Move(piece, location, next)));

        return moves;
    }

    private List<Move> computeRookMoves(Board board, Location location, Piece piece) {
        ArrayList<Move> validMoves = new ArrayList<>();

        List<Location.Shift> rookShifts = List.of(
                new Location.Shift(1, 0),
                new Location.Shift(-1, 0),
                new Location.Shift(0, 1),
                new Location.Shift(0, -1));

        computeSlidingMoves(board, location, piece, rookShifts, validMoves);

        return validMoves;
    }

    private void computeSlidingMoves(
            Board board, Location location, Piece piece, List<Location.Shift> shifts, ArrayList<Move> validMoves) {
        for (Location.Shift shift : shifts) {
            Optional<Location> currentOptional = location.shift(shift);

            while (currentOptional.isPresent()) {
                Location destination = currentOptional.get();
                Piece occupant = board.getPiece(destination);

                if (occupant == null || occupant.getColor() != piece.getColor()) {
                    validMoves.add(new Move(piece, location, destination));
                }

                if (occupant != null) {
                    break;
                }

                currentOptional = destination.shift(shift);
            }
        }
    }

    private List<Move> computeKnightMoves(Board board, Location location, Piece piece) {
        // all 8 possibilities
        ArrayList<Move> validMoves = new ArrayList<>();
        List<Location.Shift> knightShifts = List.of(
                new Location.Shift(2, 1),
                new Location.Shift(2, -1),
                new Location.Shift(-2, 1),
                new Location.Shift(-2, -1),
                new Location.Shift(1, 2),
                new Location.Shift(1, -2),
                new Location.Shift(-1, 2),
                new Location.Shift(-1, -2));
        List<Location> valid = location.getValidDestinations(knightShifts);
        for (Location l : valid) {
            if (board.getPiece(l) == null || board.getPiece(l).getColor() != piece.getColor()) {
                validMoves.add(new Move(piece, location, l));
            }
        }
        return validMoves;
    }

    private List<Move> computeBishopMoves(Board board, Location location, Piece piece) {
        ArrayList<Move> validMoves = new ArrayList<>();

        List<Location.Shift> bishopShifts = List.of(
                new Location.Shift(1, 1),
                new Location.Shift(-1, -1),
                new Location.Shift(1, -1),
                new Location.Shift(-1, 1));

        computeSlidingMoves(board, location, piece, bishopShifts, validMoves);
        return validMoves;
    }

    private List<Move> computeQueenMoves(Board board, Location location, Piece piece) {
        // Queen moves is just bishop combine with rook
        List<Move> queenMoves = computeBishopMoves(board, location, piece);
        queenMoves.addAll(computeRookMoves(board, location, piece));
        return queenMoves;
        // throw new RuntimeException("not implemented yet");
    }

    private List<Move> computeKingMoves(Board board, Location location, Piece piece) {
        ArrayList<Move> validMoves = new ArrayList<>();
        List<Location.Shift> allShifts = new ArrayList<>();

        List<Location.Shift> kingShifts = List.of(
                new Location.Shift(1, 1),
                new Location.Shift(1, -1),
                new Location.Shift(1, 0),
                new Location.Shift(-1, 1),
                new Location.Shift(-1, -1),
                new Location.Shift(-1, 0),
                new Location.Shift(0, 1),
                new Location.Shift(0, -1));

        List<Location.Shift> castleShifts = addCastles(board, piece);

        allShifts.addAll(castleShifts);
        allShifts.addAll(kingShifts);

        location.getValidDestinations(allShifts).stream()
                .filter(l -> !locationOccupiedByAllyOf(board, piece, l))
                .map(l -> new Move(piece, location, l))
                .forEach(validMoves::add);

        return validMoves;
    }

    private List<Location.Shift> addCastles(Board board, Piece piece) {
        if (board.hasMoved(piece)) {
            return List.of();
        }
        List<Location.Shift> kingShifts = new ArrayList<>();
        int row = piece.getColor() == Color.WHITE ? 1 : 8;

        // confirm queen side rook and hasn't moved and path is clear
        Location qRook = Location.fromCoordinates(1, row);
        if (isUnMovedRook(board, qRook)) {
            if (pathClear(board, 2, 3, row)) {
                kingShifts.add(new Location.Shift(-2, 0));
            }
        }

        // confirm king side rook and hasn't moved and path is clear
        Location kRook = Location.fromCoordinates(8, row);
        if (isUnMovedRook(board, kRook)) {
            if (pathClear(board, 6, 2, row)) {
                kingShifts.add(new Location.Shift(2, 0));
            }
        }
        return kingShifts;
    }

    private boolean pathClear(Board board, int xStart, int toCheck, int row) {
        for (int i = 0; i < toCheck; i++) {
            if (!locationNotOccupied(board, Location.fromCoordinates(xStart + i, row))) {
                return false;
            }
        }
        return true;
    }

    private boolean isUnMovedRook(Board board, Location rookMaybe) {
        Piece rookMaybePiece = board.getPiece(rookMaybe);
        if (rookMaybePiece != null) {
            return rookMaybePiece.getType() == PieceType.Rook && !board.hasMoved(rookMaybePiece);
        } else {
            return false;
        }
    }

    private boolean locationNotOccupied(Board board, Location location) {
        return board.getPiece(location) == null;
    }

    private boolean locationOccupiedByAllyOf(Board board, Piece piece, Location location) {
        Piece otherPiece = board.getPiece(location);
        return otherPiece != null && otherPiece.getColor() == piece.getColor();
    }

    private boolean locationOccupiedByOpponentOf(Board board, Piece piece, Location location) {
        Piece otherPiece = board.getPiece(location);
        return otherPiece != null && otherPiece.getColor() != piece.getColor();
    }

    private void moveCastleRook(Move move) {
        if (getDistance(move) < -1) { // kingside
            if (isWhite(move)) {
                moveRookColumns(8, 1, 6);
            } else {
                moveRookColumns(8, 8, 6);
            }
        } else if (getDistance(move) > 1) { // queenside
            if (isWhite(move)) {
                moveRookColumns(1, 1, 4);
            } else {
                moveRookColumns(1, 8, 4);
            }
        }
    }

    private void moveRookColumns(int colFrom, int row, int colTo) {
        moveRook(Location.fromCoordinates(colFrom, row), Location.fromCoordinates(colTo, row));
    }

    private void moveRook(Location from, Location to) {
        gameBoard.makeMove(new Move(getPiece(from), from, to));
    }

    private static boolean isWhite(Move move) {
        return move.getPiece().getColor() == Color.WHITE;
    }

    private static int getDistance(Move move) {
        return move.getFrom().col() - move.getTo().col(); // -2 if going right, +2 if left
    }

    public boolean isKingInCheck(Board testBoard, Color color) {

        for (LocatedPiece locatedPiece : testBoard.getLocatedPieces()) {

            Location location = locatedPiece.location();
            Piece piece = locatedPiece.piece();

            if (piece != null && piece.getColor() == color.opposite()) {

                ArrayList<Move> moves = new ArrayList<>(computeMoves(testBoard, location));

                for (Move move : moves) {
                    Piece target = testBoard.getPiece(move.getTo());

                    if (target != null && target.getType() == PieceType.King && target.getColor() == color) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}
