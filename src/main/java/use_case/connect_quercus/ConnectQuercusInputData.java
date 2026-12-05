package use_case.connect_quercus;

/** Values entered by the student to connect a Canvas account. */
public final class ConnectQuercusInputData {
    private final String origin;
    private final String token;

    /** Creates input data from the entered Canvas origin and access token. */
    public ConnectQuercusInputData(String origin, String token) {
        this.origin = origin;
        this.token = token;
    }

    public String getOrigin() {
        return origin;
    }

    public String getToken() {
        return token;
    }
}
