package interface_adapter.connect_quercus;

import use_case.connect_quercus.ConnectQuercusInputBoundary;
import use_case.connect_quercus.ConnectQuercusInputData;

/** Translates the connection form into a use-case request. */
public final class ConnectQuercusController {
    private final ConnectQuercusInputBoundary interactor;

    /** Creates a controller for the account-connection use case. */
    public ConnectQuercusController(ConnectQuercusInputBoundary interactor) {
        this.interactor = interactor;
    }

    /** Starts a connection using the origin and token entered in the view. */
    public void connect(String origin, String token) {
        interactor.execute(new ConnectQuercusInputData(origin, token));
    }
}