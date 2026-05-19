package com.build.ecom.common.model;

/** Quản trị viên hệ thống. */
public class Admin extends User {

    public Admin() {
        super();
        setRole(Role.ADMIN);
        setStatus(Status.ACTIVE);
    }

    public Admin(int id, String name, String email, Status status) {
        super(id, name, email, Role.ADMIN, status);
    }
}
