package pl.farewatch.fares;

public class FareFetchException extends Exception {
    public FareFetchException(String message) {
        super(message);
    }

    public FareFetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
