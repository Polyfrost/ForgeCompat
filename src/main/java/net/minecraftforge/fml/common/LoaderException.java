package net.minecraftforge.fml.common;

@SuppressWarnings("serial") // the original class declares no serialVersionUID
public class LoaderException extends RuntimeException {
    public LoaderException(Throwable cause) {
        super(cause);
    }

    public LoaderException(String message) {
        super(message);
    }

    public LoaderException() {
    }
}
