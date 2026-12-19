package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.util.Validator;

/** Stable identifier and display contract for clinic records. */
public abstract class MedicalEntity {
    private final String id;
    protected MedicalEntity(String id) { this.id = Validator.id(id); }
    public final String getId() { return id; }
    public abstract String describe();

    @Override public final boolean equals(Object other) {
        return other != null && getClass() == other.getClass() && id.equals(((MedicalEntity) other).id);
    }
    @Override public final int hashCode() { return 31 * getClass().hashCode() + id.hashCode(); }
}
