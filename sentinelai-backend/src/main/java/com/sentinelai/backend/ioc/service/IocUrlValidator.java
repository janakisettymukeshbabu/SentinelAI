package com.sentinelai.backend.ioc.service;

import com.sentinelai.backend.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validates and normalizes IOC URLs.
 * Enforces strict HTTP/HTTPS scheme restrictions and rejects SSRF targets
 * such as localhost, link-local metadata addresses, and private RFC-1918 addresses.
 *
 * <p><strong>CRITICAL SECURITY INVARIANT:</strong> This validator only inspects syntax
 * and host representation. It NEVER executes an HTTP GET, POST, or connect against
 * the suspicious URL.</p>
 */
@Component
public class IocUrlValidator {

    private static final Pattern IPV4_PATTERN = Pattern.compile("^(\\d{1,3}\\.){3}\\d{1,3}$");
    private static final Pattern DOMAIN_PATTERN = Pattern.compile("^(?!-)[A-Za-z0-9-]{1,63}(?<!-)(\\.[A-Za-z0-9-]{1,63}(?<!-))*\\.[A-Za-z]{2,}$");
    private static final Pattern HASH_PATTERN = Pattern.compile("^[a-fA-F0-9]{32}$|^[a-fA-F0-9]{40}$|^[a-fA-F0-9]{64}$");

    /**
     * General dispatcher validating and normalizing any supported IOC type.
     */
    public String validateAndNormalize(com.sentinelai.backend.ioc.model.IocType type, String rawValue) {
        if (type == null || type == com.sentinelai.backend.ioc.model.IocType.URL) {
            return validateAndNormalizeUrl(rawValue);
        }
        return switch (type) {
            case DOMAIN -> validateAndNormalizeDomain(rawValue);
            case IP -> validateAndNormalizeIp(rawValue);
            case HASH -> validateAndNormalizeHash(rawValue);
            default -> validateAndNormalizeUrl(rawValue);
        };
    }

    /**
     * Validates and returns a safely normalized domain string.
     */
    public String validateAndNormalizeDomain(String rawDomain) {
        if (rawDomain == null || rawDomain.trim().isEmpty()) {
            throw new BadRequestException("IOC domain value cannot be null or empty.");
        }
        String domain = rawDomain.trim().toLowerCase(Locale.ROOT);
        if (domain.startsWith("http://")) domain = domain.substring(7);
        if (domain.startsWith("https://")) domain = domain.substring(8);
        int slashIdx = domain.indexOf('/');
        if (slashIdx != -1) domain = domain.substring(0, slashIdx);
        int colonIdx = domain.indexOf(':');
        if (colonIdx != -1) domain = domain.substring(0, colonIdx);

        if (domain.isBlank()) {
            throw new BadRequestException("Invalid domain: cannot be empty.");
        }

        if ("localhost".equals(domain) || domain.endsWith(".localhost") || domain.endsWith(".local") || domain.endsWith(".internal")) {
            throw new BadRequestException("Submission of local/internal domain names is prohibited.");
        }

        if (!DOMAIN_PATTERN.matcher(domain).matches()) {
            throw new BadRequestException("Invalid domain syntax: '" + domain + "'. Must be a fully-qualified domain name.");
        }

        return domain;
    }

    /**
     * Validates and returns a safely normalized public IPv4 address string.
     */
    public String validateAndNormalizeIp(String rawIp) {
        if (rawIp == null || rawIp.trim().isEmpty()) {
            throw new BadRequestException("IOC IP value cannot be null or empty.");
        }
        String ip = rawIp.trim().toLowerCase(Locale.ROOT);
        if (ip.startsWith("http://")) ip = ip.substring(7);
        if (ip.startsWith("https://")) ip = ip.substring(8);
        int slashIdx = ip.indexOf('/');
        if (slashIdx != -1) ip = ip.substring(0, slashIdx);
        int colonIdx = ip.indexOf(':');
        if (colonIdx != -1 && !ip.contains("::")) ip = ip.substring(0, colonIdx);

        if (!IPV4_PATTERN.matcher(ip).matches()) {
            throw new BadRequestException("Invalid IPv4 address format: '" + ip + "'.");
        }

        if (isPrivateOrLoopbackHost(ip)) {
            throw new BadRequestException("Submission of private, loopback, or cloud-metadata IP addresses is prohibited.");
        }

        return ip;
    }

    /**
     * Validates and returns a normalized lowercase hex string for MD5, SHA-1, or SHA-256 file hashes.
     */
    public String validateAndNormalizeHash(String rawHash) {
        if (rawHash == null || rawHash.trim().isEmpty()) {
            throw new BadRequestException("IOC file hash cannot be null or empty.");
        }
        String hash = rawHash.trim().toLowerCase(Locale.ROOT);
        if (!HASH_PATTERN.matcher(hash).matches()) {
            throw new BadRequestException("Invalid file hash. Must be MD5 (32-char), SHA-1 (40-char), or SHA-256 (64-char) hexadecimal string.");
        }
        return hash;
    }

    /**
     * Validates and returns a safely normalized URL string.
     *
     * @param rawUrl the unverified URL input from the client
     * @return normalized URL string
     * @throws BadRequestException if the URL is invalid, non-HTTP(S), or targets internal infrastructure
     */
    public String validateAndNormalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) {
            throw new BadRequestException("IOC value URL cannot be null or empty.");
        }

        String trimmed = rawUrl.trim();

        // 1. Syntax & Scheme validation
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new BadRequestException("Invalid URL syntax: " + e.getMessage());
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            throw new BadRequestException("URL must include an explicit scheme (e.g. https://).");
        }

        scheme = scheme.toLowerCase(Locale.ROOT);
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            throw new BadRequestException("Only 'http' and 'https' schemes are permitted for IOC investigation.");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BadRequestException("URL must contain a valid domain or host.");
        }

        String hostLower = host.toLowerCase(Locale.ROOT);

        // 2. SSRF checks: Localhost and internal names
        if ("localhost".equals(hostLower) || hostLower.endsWith(".localhost") || hostLower.endsWith(".local") || hostLower.endsWith(".internal")) {
            throw new BadRequestException("Submission of local/internal domain names is prohibited.");
        }

        // 3. SSRF checks: IP address boundaries
        if (isPrivateOrLoopbackHost(hostLower)) {
            throw new BadRequestException("Submission of private, loopback, or cloud-metadata IP addresses is prohibited.");
        }

        // Return normalized string
        try {
            URI normalized = new URI(
                    scheme,
                    uri.getUserInfo(),
                    hostLower,
                    uri.getPort(),
                    uri.getPath() == null || uri.getPath().isEmpty() ? "/" : uri.getPath(),
                    uri.getQuery(),
                    uri.getFragment()
            );
            return normalized.toASCIIString();
        } catch (URISyntaxException e) {
            return trimmed;
        }
    }

    private boolean isPrivateOrLoopbackHost(String host) {
        // Direct loopback string checks
        if ("127.0.0.1".equals(host) || "0.0.0.0".equals(host) || "::1".equals(host) || "[::1]".equals(host)) {
            return true;
        }

        // Check if host is an IPv4 address literal
        if (IPV4_PATTERN.matcher(host).matches()) {
            try {
                InetAddress addr = InetAddress.getByName(host);
                return addr.isLoopbackAddress()
                        || addr.isSiteLocalAddress()
                        || addr.isLinkLocalAddress()
                        || addr.isAnyLocalAddress()
                        || isCloudMetadataIp(host);
            } catch (UnknownHostException e) {
                return false;
            }
        }

        return false;
    }

    private boolean isCloudMetadataIp(String host) {
        // AWS / GCP / Azure link-local instance metadata service
        return host.startsWith("169.254.");
    }
}
