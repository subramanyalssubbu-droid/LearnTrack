package exception;

public final class NotFoundException extends ApiException {
    private static final long serialVersionUID = 1L;
    public NotFoundException(String message) {
        super(404, "NOT_FOUND", message);
    }
}
