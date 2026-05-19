package com.build.ecom.common.model;

/** Người đặt giá trong phiên đấu giá. */
public class Bidder extends User {

    public Bidder() {
        super();
        setRole(Role.BIDDER);
        setStatus(Status.ACTIVE);
    }

    public Bidder(int id, String name, String email, Status status) {
        super(id, name, email, Role.BIDDER, status);
    }
}
