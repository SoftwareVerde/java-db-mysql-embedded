package com.softwareverde.database.mysql.embedded;

import com.softwareverde.logging.Logger;
import com.softwareverde.logging.LoggerInstance;
import com.softwareverde.util.Util;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.Deque;

public class ProcessOutputLogger extends Thread {
    protected static final int CAPTURED_LINE_COUNT = 200;

    protected final InputStream _inputStream;
    protected final LoggerInstance _loggerInstance;
    protected final Deque<String> _capturedLines = new ArrayDeque<String>();

    public ProcessOutputLogger(final InputStream inputStream, final LoggerInstance loggerInstance) {
        _inputStream = inputStream;
        _loggerInstance = loggerInstance;

        this.setName("Process Output Logger");
        this.setUncaughtExceptionHandler(new UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(final Thread thread, final Throwable exception) {
                Logger.debug(exception);
            }
        });
    }

    protected void _captureLine(final String line) {
        synchronized (_capturedLines) {
            _capturedLines.addLast(line);
            while (_capturedLines.size() > CAPTURED_LINE_COUNT) {
                _capturedLines.removeFirst();
            }
        }
    }

    @Override
    public void run() {
        try (
            final InputStreamReader inputStreamReader = new InputStreamReader(_inputStream);
            final BufferedReader contentReader = new BufferedReader(inputStreamReader)
        ) {
            String line;
            while ((line = contentReader.readLine()) != null) {
                _loggerInstance.trace(line);
                _captureLine(line);
            }
        }
        catch (final Exception exception) { }
        finally {
            _loggerInstance.trace("ProcessOutputLogger exiting.");
        }
    }

    /**
     * Returns the most recent lines written by the process, so failures can be reported to the caller.
     */
    public String getOutput() {
        synchronized (_capturedLines) {
            return String.join("\n", _capturedLines);
        }
    }
}
