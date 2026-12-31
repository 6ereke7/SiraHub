package com.sirahub.model;

import java.util.List;

/** Everything the My Network page shows, read with one database connection. */
public class NetworkOverview {

    private final List<NetworkMember> received;
    private final List<NetworkMember> sent;
    private final List<NetworkMember> connected;
    private final int connectedCount;
    private final List<NetworkMember> results;

    public NetworkOverview(List<NetworkMember> received, List<NetworkMember> sent, List<NetworkMember> connected,
            int connectedCount, List<NetworkMember> results) {
        this.received = received;
        this.sent = sent;
        this.connected = connected;
        this.connectedCount = connectedCount;
        this.results = results;
    }

    public List<NetworkMember> getReceived() {
        return received;
    }

    public List<NetworkMember> getSent() {
        return sent;
    }

    public List<NetworkMember> getConnected() {
        return connected;
    }

    public int getConnectedCount() {
        return connectedCount;
    }

    /** Search results, or null when nobody searched. */
    public List<NetworkMember> getResults() {
        return results;
    }
}
