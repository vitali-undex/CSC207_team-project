package use_case.connect_quercus;

import java.io.IOException;

/** Validates a Canvas account and returns its identity and active courses. */
public interface ConnectQuercusDataAccessInterface {
    /** Validates credentials and returns account identity and active courses. */
    ConnectQuercusOutputData connect(String origin, String token) throws IOException;
}
