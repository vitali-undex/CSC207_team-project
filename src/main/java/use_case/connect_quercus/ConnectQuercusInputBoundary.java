package use_case.connect_quercus;

/** Input boundary for connecting a Quercus account. */
public interface ConnectQuercusInputBoundary {
    /** Validates the supplied account details and presents the result. */
    void execute(ConnectQuercusInputData inputData);
}
