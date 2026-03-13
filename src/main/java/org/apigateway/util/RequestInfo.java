package org.apigateway.util;

public class RequestInfo {

    private int count;
    private long startTime;

    public RequestInfo(int count, long startTime) {
        this.count = count;
        this.startTime = startTime;
    }

    public int getCount() {
        return count;
    }

    public void increment() {
        count++;
    }

    public long getStartTime() {
        return startTime;
    }

    public void reset(long time) {
        this.count = 1;
        this.startTime = time;
    }
}
