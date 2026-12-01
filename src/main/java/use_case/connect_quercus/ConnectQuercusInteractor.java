package use_case.connect_quercus;

import java.io.IOException;

/** Coordinates account validation without depending on Canvas or Swing details. */
public final class ConnectQuercusInteractor implements ConnectQuercusInputBoundary {
    private final ConnectQuercusDataAccessInterface dataAccess;
    private final ConnectQuercusOutputBoundary presenter;

    /** Creates the connection use case with its data-access and output boundaries. */
    public ConnectQuercusInteractor(ConnectQuercusDataAccessInterface dataAccess,
                                    ConnectQuercusOutputBoundary presenter) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
    }

    @Override
    public void execute(ConnectQuercusInputData inputData) {
        if (inputData == null || inputData.getOrigin() == null
                || inputData.getOrigin().isBlank()) {
            presenter.prepareFailView("Enter a Canvas server address.");
            return;
        }
        if (inputData.getToken() == null || inputData.getToken().isBlank()) {
            presenter.prepareFailView("Enter your Quercus access token.");
            return;
        }

        try {
            final ConnectQuercusOutputData account =
                    dataAccess.connect(inputData.getOrigin().strip(), inputData.getToken().strip());
            presenter.prepareSuccessView(account);
        }
        catch (IOException exception) {
            final String message = exception.getMessage();
            presenter.prepareFailView(message == null || message.isBlank()
                    ? "Could not connect to Quercus." : message);
        }
    }
}
