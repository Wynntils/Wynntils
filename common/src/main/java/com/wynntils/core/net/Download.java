/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.core.net;

import com.wynntils.core.WynntilsMod;
import com.wynntils.core.components.Managers;
import com.wynntils.core.net.event.NetResultProcessedEvent;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import org.apache.commons.io.FileUtils;

public class Download extends NetResult {
    private final File localFile;

    // Saved since we might need to get timestamps from the HttpResponse
    private CompletableFuture<HttpResponse<Path>> httpResponse = null;
    private volatile boolean usedCacheFallback = false;

    public Download(String desc, File localFile, NetResultProcessedEvent processedEvent) {
        super("DL:" + desc, null, processedEvent); // Only use cached file
        this.localFile = localFile;
    }

    public Download(String desc, File localFile, HttpRequest request, NetResultProcessedEvent processedEvent) {
        super("DL:" + desc, request, processedEvent);
        this.localFile = localFile;
    }

    public long getResponseTimestamp() {
        if (usedCacheFallback) {
            return localFile.lastModified();
        }

        if (httpResponse == null) {
            // We have either not yet made the request, or we have read from the cache
            // In either case, the best we can do is to return the current time
            return System.currentTimeMillis();
        }

        try {
            HttpHeaders headers = httpResponse.get().headers();
            OptionalLong a = headers.firstValueAsLong("timestamp");
            if (a.isEmpty()) return System.currentTimeMillis();
            return a.getAsLong();
        } catch (InterruptedException | ExecutionException e) {
            return System.currentTimeMillis();
        }
    }

    @Override
    protected void onHandlingFailed() {
        // If handling of the file failed, our cache might be bad. Remove it so we
        // try to re-download the file next time
        WynntilsMod.warn("Deleting cached file due to handling error: " + localFile);
        FileUtils.deleteQuietly(localFile);
    }

    @Override
    protected CompletableFuture<InputStream> getInputStreamFuture() {
        if (request == null) {
            // File is already in downloaded, just read from the cache
            return CompletableFuture.supplyAsync(this::getFileInputStreamFromCache);
        }

        String tempFileSuffix = ".tmp";
        File tempFile = new File(localFile.getParentFile(), localFile.getName() + tempFileSuffix);

        prepareForDownload(tempFile);

        return getDownloadInputStreamFuture(tempFile)
                .thenApply(response -> {
                    int status = response.statusCode();
                    if (status < 200 || status >= 300) {
                        throw new CompletionException(
                                new IOException("Unexpected HTTP status " + status + " for " + request.uri()));
                    }

                    promoteTempFile(tempFile);
                    return getFileInputStreamFromCache();
                })
                .exceptionally(throwable -> {
                    FileUtils.deleteQuietly(tempFile);

                    if (!localFile.exists()) {
                        if (throwable instanceof CompletionException ce) {
                            throw ce;
                        } else {
                            throw new CompletionException(throwable);
                        }
                    }

                    WynntilsMod.warn("Download failed for "
                            + localFile.getName()
                            + ", falling back to cached version: "
                            + (throwable.getCause() != null ? throwable.getCause() : throwable));
                    usedCacheFallback = true;

                    return getFileInputStreamFromCache();
                });
    }

    private CompletableFuture<HttpResponse<Path>> getDownloadInputStreamFuture(File targetFile) {
        CompletableFuture<HttpResponse<Path>> future =
                Managers.Net.HTTP_CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofFile(targetFile.toPath()));

        // We must save the response so we can get the timestamp
        this.httpResponse = future;
        return future;
    }

    private InputStream getFileInputStreamFromCache() {
        try {
            return new FileInputStream(localFile);
        } catch (FileNotFoundException e) {
            // This should not happen; we have checked for the file
            WynntilsMod.error("File went missing from cache", e);
            return new ByteArrayInputStream(new byte[0]);
        }
    }

    private void promoteTempFile(File tempFile) {
        try {
            Files.move(
                    tempFile.toPath(),
                    localFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new CompletionException(e);
        }
    }

    private void prepareForDownload(File targetFile) {
        FileUtils.deleteQuietly(targetFile);
        try {
            FileUtils.forceMkdirParent(targetFile);
        } catch (IOException e) {
            WynntilsMod.error("Failed to create directories needed for " + targetFile, e);
        }
    }
}
