package net.minecraftforge.fml.common;

public class LoaderException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public LoaderException(Throwable cause) {
        super(cause);
    }

    public LoaderException(String message) {
        super(message);
    }

    public LoaderException() {
    }
}
