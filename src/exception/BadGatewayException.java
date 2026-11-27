package exception;

public final class BadGatewayException extends ApiException {
    private static final long serialVersionUID = 1L;
    public BadGatewayException(String message) {
        super(502, "BAD_GATEWAY", message);
    }
}
