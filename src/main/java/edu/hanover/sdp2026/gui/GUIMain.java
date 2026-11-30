package edu.hanover.sdp2026.gui;

import edu.hanover.sdp2026.core.BoardView;
import edu.hanover.sdp2026.core.Interactor;
import edu.hanover.sdp2026.core.Presenter;

/* Placeholder class for now */
public class GUIMain implements Presenter {
    private Interactor interactor;
    private BoardView view;

    public void setInteractor(Interactor interactor) {
        this.interactor = interactor;
    }

    @Override
    public void start() {
        if (interactor == null) {
            throw new IllegalStateException("An interactor must be set before starting.");
        }

        view = interactor.snapshot();
        render(view);
    }

    @Override
    public void render(BoardView view) {
        this.view = view;
        // TODO: Draw the board from the snapshot and highlight the selected square and destinations
        // When the board GUI is implemented.
    }
}
