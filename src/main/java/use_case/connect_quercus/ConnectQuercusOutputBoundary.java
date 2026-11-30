package use_case.connect_quercus;

/**
 * The output boundary for the quercus connection use case, to be implemented by the presenter.
 */
public interface ConnectQuercusOutputBoundary {
    /**
     * Shows a message confirming a successful API connection to Quercus.
     * @param outputData
     */
    void prepareSuccessView(ConnectQuercusOutputBoundary outputData);
    void prepareFailView
}
