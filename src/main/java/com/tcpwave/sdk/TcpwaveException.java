package com.tcpwave.sdk;

/** Raised when the TCPWave API returns an error, carrying the HTTP status and raw body. */
public class TcpwaveException extends Exception {
    private final int status;
    private final String body;

    public TcpwaveException(int status, String body) {
        super("HTTP " + status + ": " + (body != null && body.length() > 300 ? body.substring(0, 300) : body));
        this.status = status;
        this.body = body;
    }

    public int getStatus() { return status; }
    public String getBody() { return body; }
}
