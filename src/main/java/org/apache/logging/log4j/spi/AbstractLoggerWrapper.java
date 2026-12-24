package org.apache.logging.log4j.spi;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.message.Message;
import org.apache.logging.log4j.message.MessageFactory;

@SuppressWarnings("serial") // the original class declares no serialVersionUID
public class AbstractLoggerWrapper extends ExtendedLoggerWrapper {
    @SuppressWarnings("HidingField") // log4j 2.0 API that old mods link against
    protected final AbstractLogger logger;

    public AbstractLoggerWrapper(AbstractLogger logger, String name, MessageFactory messageFactory) {
        super(logger, name, messageFactory);
        this.logger = logger;
    }

    public void log(Marker marker, String fqcn, Level level, Message message, Throwable t) {
        logger.logMessage(fqcn, level, marker, message, t);
    }
}
