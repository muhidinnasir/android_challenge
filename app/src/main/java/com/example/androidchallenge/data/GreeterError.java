package com.example.androidchallenge.data;

/**
 * Why a greeting request failed, in terms the UI can act on. Keeps gRPC types out of
 * the UI layer.
 */
public enum GreeterError {
    /** The server could not be reached: not running, or no network. */
    UNREACHABLE,
    /** The server did not answer within the request deadline. */
    TIMEOUT,
    /** The server answered with an error status. */
    SERVER,
    /** The call failed for a reason that did not come from gRPC. */
    UNKNOWN
}
