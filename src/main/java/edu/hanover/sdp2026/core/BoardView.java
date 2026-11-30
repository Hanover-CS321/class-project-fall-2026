package edu.hanover.sdp2026.core;

import edu.hanover.sdp2026.core.game.Color;
import edu.hanover.sdp2026.core.game.LocatedPiece;
import edu.hanover.sdp2026.core.game.Location;
import edu.hanover.sdp2026.core.game.Move;
import java.util.List;
import java.util.Set;

/** An immutable snapshot of everything a view needs to draw the board and its status. */
public record BoardView(
        Set<LocatedPiece> pieces, Location selected, List<Move> possibleMoves, Color turn, Status status) {}
