package io.sourceripple.shared.infrastructure.logging;

import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.encoder.EncoderBase;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.logging.logback.StructuredLogEncoder;

public class MaskingLogEncoder extends EncoderBase<ILoggingEvent> {

    private EncoderBase<ILoggingEvent> delegate;
    private Charset charset = StandardCharsets.UTF_8;
    private String format;
    private String pattern;
    private boolean structured;

    public void setCharset(Charset charset) {
        this.charset = charset;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    @Override
    public void start() {
        structured = format != null && !format.isBlank();
        if (structured) {
            var encoder = new StructuredLogEncoder();
            encoder.setFormat(format);
            encoder.setCharset(charset);
            delegate = encoder;
        } else {
            var encoder = new PatternLayoutEncoder();
            encoder.setPattern(pattern);
            encoder.setCharset(charset);
            delegate = encoder;
        }
        delegate.setContext(getContext());
        delegate.start();
        super.start();
    }

    @Override
    public void stop() {
        if (delegate != null) {
            delegate.stop();
        }
        super.stop();
    }

    @Override
    public byte[] headerBytes() {
        return delegate.headerBytes();
    }

    @Override
    public byte[] encode(ILoggingEvent event) {
        String formatted = new String(delegate.encode(event), charset);
        String masked = structured ? LogRedactor.structured(formatted) : LogRedactor.text(formatted);
        return masked.getBytes(charset);
    }

    @Override
    public byte[] footerBytes() {
        return delegate.footerBytes();
    }
}
