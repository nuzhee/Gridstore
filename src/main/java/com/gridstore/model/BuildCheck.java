package com.gridstore.model;

public final class BuildCheck {
    public enum Status {
        OK, PROBLEM, WAITING, UNKNOWN
    }

    private final String name;
    private final Status status;
    private final String detail;

    public BuildCheck(String name, Status status, String detail) {
        this.name = name;
        this.status = status;
        this.detail = detail;
    }

    public String getName() {
        return name;
    }

    public Status getStatus() {
        return status;
    }

    public boolean blocksBuild() {
        return status == Status.PROBLEM || status == Status.UNKNOWN;
    }

    public String getDetail() {
        return detail;
    }
}
