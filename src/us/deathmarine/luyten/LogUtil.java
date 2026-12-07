/*
 * Created by Sodinger on 2026-12-04.
 * - Captures System.out/System.err and uncaught exceptions into itwins.log
 *   next to the running jar/exe.
 * Modified by Sodinger on 2026-12-06:
 * - Added action() for user operation logging.
 * Modified by Sodinger on 2026-12-07:
 * - Added readLogText() so the Help menu can display recent log output.
 * Copyright (c) 2026, Sodinger.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package us.deathmarine.luyten;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.RandomAccessFile;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.CodeSource;
import java.text.SimpleDateFormat;
import java.util.Date;

public final class LogUtil {

    private static final String LOG_FILE_NAME = "itwins.log";
    private static final int MAX_LOG_READ_BYTES = 1024 * 1024;
    private static final ThreadLocal<SimpleDateFormat> DATE_FORMAT =
            new ThreadLocal<SimpleDateFormat>() {
                @Override
                protected SimpleDateFormat initialValue() {
                    return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
                }
            };
    private static boolean initialized = false;

    private LogUtil() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        File logFile = resolveLogFile();
        PrintStream fileOut;
        try {
            fileOut = new PrintStream(new FileOutputStream(logFile, true), true, "UTF-8");
        } catch (Exception e) {
            System.err.println("[LogUtil] Unable to open log file: " + logFile.getAbsolutePath());
            e.printStackTrace(System.err);
            return;
        }

        System.setOut(tee(System.out, fileOut));
        System.setErr(tee(System.err, fileOut));
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable throwable) {
                error("Uncaught exception in thread '" + thread.getName() + "'", throwable);
            }
        });

        info("=== Session started ===");
        info("Log file: " + logFile.getAbsolutePath());
        info("Java: " + System.getProperty("java.version") + " (" + System.getProperty("java.home") + ")");
        info("Working directory: " + System.getProperty("user.dir"));
    }

    public static void info(String message) {
        System.out.println(message);
    }

    public static void error(String message, Throwable throwable) {
        System.err.println(message);
        if (throwable != null) {
            throwable.printStackTrace(System.err);
        }
    }

    public static void action(String message) {
        info("[ACTION] " + message);
    }

    public static String readLogText() {
        File logFile = resolveLogFile();
        if (!logFile.isFile()) {
            return "";
        }
        try (RandomAccessFile reader = new RandomAccessFile(logFile, "r")) {
            long length = reader.length();
            long start = Math.max(0, length - MAX_LOG_READ_BYTES);
            reader.seek(start);
            byte[] bytes = new byte[(int) (length - start)];
            reader.readFully(bytes);
            String text = new String(bytes, StandardCharsets.UTF_8);
            if (start > 0) {
                int firstNewLine = text.indexOf('\n');
                text = firstNewLine >= 0 && firstNewLine + 1 < text.length()
                        ? text.substring(firstNewLine + 1)
                        : "";
            }
            return text;
        } catch (Exception e) {
            error("Failed to read log file: " + logFile.getAbsolutePath(), e);
            return "";
        }
    }

    private static PrintStream tee(PrintStream original, PrintStream fileOut) {
        final OutputStream log = new TimestampedOutputStream(fileOut);
        OutputStream both = new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                original.write(b);
                log.write(b);
            }

            @Override
            public void write(byte[] bytes, int offset, int length) throws IOException {
                original.write(bytes, offset, length);
                log.write(bytes, offset, length);
            }

            @Override
            public void flush() throws IOException {
                original.flush();
                log.flush();
            }
        };
        try {
            return new PrintStream(both, true, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return new PrintStream(both, true);
        }
    }

    private static File resolveLogFile() {
        return new File(getRunDirectory(), LOG_FILE_NAME);
    }

    private static File getRunDirectory() {
        try {
            CodeSource codeSource = LogUtil.class.getProtectionDomain().getCodeSource();
            if (codeSource != null && codeSource.getLocation() != null) {
                File location = new File(codeSource.getLocation().toURI());
                if (location.isFile()) {
                    location = location.getParentFile();
                }
                if (location != null && location.isDirectory()) {
                    return location;
                }
            }
        } catch (Exception ignored) {
        }
        return new File(System.getProperty("user.dir", "."));
    }

    private static String timestamp() {
        return DATE_FORMAT.get().format(new Date());
    }

    private static final class TimestampedOutputStream extends OutputStream {
        private final OutputStream delegate;
        private final ByteArrayOutputStream line = new ByteArrayOutputStream();

        TimestampedOutputStream(OutputStream delegate) {
            this.delegate = delegate;
        }

        @Override
        public void write(int b) throws IOException {
            if (b == '\n') {
                writeLine();
            } else if (b != '\r') {
                line.write(b);
            }
        }

        @Override
        public void write(byte[] bytes, int offset, int length) throws IOException {
            for (int i = offset; i < offset + length; i++) {
                write(bytes[i] & 0xFF);
            }
        }

        private void writeLine() throws IOException {
            byte[] content = line.toByteArray();
            line.reset();
            delegate.write(("[" + timestamp() + "] ").getBytes("UTF-8"));
            delegate.write(content);
            delegate.write('\n');
            delegate.flush();
        }

        @Override
        public void flush() throws IOException {
            if (line.size() > 0) {
                writeLine();
            }
            delegate.flush();
        }
    }
}
