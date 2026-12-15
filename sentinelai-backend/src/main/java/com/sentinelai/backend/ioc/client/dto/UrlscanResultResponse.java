package com.sentinelai.backend.ioc.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UrlscanResultResponse {

    private Page page;
    private Verdicts verdicts;
    private Task task;
    private Lists lists;
    private Stats stats;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Page {
        private String url;
        private String domain;
        private String country;
        private String city;
        private String server;
        private String ip;
        private String ptr;
        private String asn;
        private String asnname;
        private String title;
        private String tlsIssuer;
        private Integer status;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Verdicts {
        private VerdictSection overall;
        private VerdictSection urlscan;
        private Engines engines;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VerdictSection {
        private Integer score;
        private Boolean malicious;
        private List<String> categories = new ArrayList<>();
        private List<String> brands = new ArrayList<>();
        private List<String> tags = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Engines {
        private Integer score;
        private Boolean malicious;
        private List<String> verdicts = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Task {
        private String uuid;
        private String time;
        private String url;
        private String visibility;
        private String reportURL;
        private String screenshotURL;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Lists {
        private List<String> ips = new ArrayList<>();
        private List<String> countries = new ArrayList<>();
        private List<String> asns = new ArrayList<>();
        private List<String> domains = new ArrayList<>();
        private List<String> servers = new ArrayList<>();
        private List<String> urls = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Stats {
        private Integer uniqIPs;
        private Integer uniqCountries;
        private Integer dataLength;
        private Integer encodedDataLength;
        private Integer requests;
    }
}
