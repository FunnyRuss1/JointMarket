package ru.jointmarket.market;

public final class OperationResult {
    private final boolean successful;
    private final String message;

    private OperationResult(boolean successful, String message) {
        this.successful = successful;
        this.message = message;
    }

    public static OperationResult success(String message) {
        return new OperationResult(true, message);
    }

    public static OperationResult failure(String message) {
        return new OperationResult(false, message);
    }

    public boolean isSuccessful() {
        return successful;
    }

    public String getMessage() {
        return message;
    }
}

