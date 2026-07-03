package com.tcpwave.sdk;

import java.util.Map;

/** Provision a subnet, an object and a DHCP scope — the 20-line tour. */
public final class Quickstart {
    public static void main(String[] args) throws Exception {
        TcpwaveClient tw = TcpwaveClient.withToken(
                System.getenv("TCPWAVE_URL"), System.getenv("TCPWAVE_TOKEN"));

        tw.put("v2/subnet", Map.of(
                "address", "10.40.8.0", "mask", 24,
                "organization_name", "Acme", "name", "branch-042"));

        tw.put("v2/object", Map.of(
                "address", "10.40.8.10", "name", "core-sw-042",
                "subnet_address", "10.40.8.0", "organization_name", "Acme"));

        tw.post("scope/create", Map.of(
                "name", "branch-042-pool", "subnet_address", "10.40.8.0",
                "start_address", "10.40.8.100", "end_address", "10.40.8.200",
                "organization_name", "Acme"));

        System.out.println(tw.get("hierarchy/network/list",
                Map.of("organization_name", "Acme")).toPrettyString());
    }
}
