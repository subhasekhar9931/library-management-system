package com.library.model;

/** A physical library location. */
public class Branch {
    private final String branchId;
    private final String name;
    private final String address;

    public Branch(String branchId, String name, String address) {
        this.branchId = branchId;
        this.name = name;
        this.address = address;
    }

    public String getBranchId() {
        return branchId;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    @Override
    public String toString() {
        return name + " (" + branchId + ")";
    }
}
