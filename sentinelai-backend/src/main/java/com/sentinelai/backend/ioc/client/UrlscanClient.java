package com.sentinelai.backend.ioc.client;

import com.sentinelai.backend.ioc.client.dto.UrlscanResultResponse;
import com.sentinelai.backend.ioc.client.dto.UrlscanSubmitResponse;

import java.util.Optional;

/**
 * Client interface for urlscan.io API integration.
 * Adheres to server-side authentication using the {@code API-Key} header.
 */
public interface UrlscanClient {

    /**
     * Submits a URL to urlscan.io for scanning.
     *
     * @param url suspicious target URL to scan
     * @param visibility scan visibility (e.g. "unlisted", "public", "private")
     * @return submission details including submission UUID
     */
    UrlscanSubmitResponse submitScan(String url, String visibility);

    /**
     * Retrieves the scan result for a given task UUID.
     * Returns empty if the scan is still running (HTTP 404 from urlscan).
     *
     * @param uuid task UUID from prior submission
     * @return scan result if completed, or empty if still pending
     */
    Optional<UrlscanResultResponse> getScanResult(String uuid);

    /**
     * Polls the result with backoff until completion or timeout.
     *
     * @param uuid task UUID from submission
     * @return scan result once completed
     */
    UrlscanResultResponse pollScanResult(String uuid);

    /**
     * Checks if the urlscan.io client is configured with a valid API key.
     */
    boolean isConfigured();
}
