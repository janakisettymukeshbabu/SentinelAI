package com.sentinelai.backend.asset.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Embedded (not a separate collection) - mirrors the frontend's
 * {@code NetworkPort} exactly (see {@code src/types/asset.types.ts}).
 * Stored inline within {@code Asset.networkPorts}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NetworkPort {

    private int port;
    private NetworkProtocol protocol;
    private String service;
    private PortState state;
}
