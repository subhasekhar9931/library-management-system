package com.library.model;

/** Tracks a copy moving from one branch to another. */
public class TransferRecord {
    public enum Status { IN_TRANSIT, COMPLETED }

    private final String transferId;
    private final String copyId;
    private final String fromBranchId;
    private final String toBranchId;
    private Status status = Status.IN_TRANSIT;

    public TransferRecord(String transferId, String copyId, String fromBranchId, String toBranchId) {
        this.transferId = transferId;
        this.copyId = copyId;
        this.fromBranchId = fromBranchId;
        this.toBranchId = toBranchId;
    }

    public void complete() {
        this.status = Status.COMPLETED;
    }

    public String getTransferId() {
        return transferId;
    }

    public String getCopyId() {
        return copyId;
    }

    public String getFromBranchId() {
        return fromBranchId;
    }

    public String getToBranchId() {
        return toBranchId;
    }

    public Status getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return transferId + " [" + copyId + ": " + fromBranchId + " -> " + toBranchId + ", " + status + "]";
    }
}
