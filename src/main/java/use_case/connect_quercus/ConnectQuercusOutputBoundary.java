package use_case.connect_quercus;

/**
 * The output boundary for the quercus connection use case, to be implemented by the presenter.
 */
public interface ConnectQuercusOutputBoundary {
    /**
     * Shows a message confirming a successful API connection to Quercus.
     *
     * @param outputData the data
     */
    void prepareSuccessView(ConnectQuercusOutputData outputData);

    /** Shows a useful message when a connection attempt fails.
     *
     * @param errorMessage a string explaining why the failure to connect to Quercus occurred
     */
    void prepareFailView(String errorMessage);

}
