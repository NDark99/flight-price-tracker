package pl.psprice.checker;

public class PriceFetchException extends Exception {
    public PriceFetchException(String message) {
        super(message);
    }

    public PriceFetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
