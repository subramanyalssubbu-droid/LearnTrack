package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.util.Validator;

public abstract class Person extends MedicalEntity {
    private String name;
    protected Person(String id, String name) {
        super(id);
        this.name = Validator.required(name, "Name");
    }
    public final String getName() { return name; }
    public final void setName(String name) { this.name = Validator.required(name, "Name"); }
}
