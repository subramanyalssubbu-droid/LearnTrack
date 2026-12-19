package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.util.Validator;

public final class Patient extends Person implements Cloneable {
    private int age;
    private Contact contact;

    /** Mutable nested state so copying cannot accidentally share patient contact data. */
    private static final class Contact {
        private String phone;
        private Contact(String phone) { this.phone = Validator.required(phone, "Phone"); }
    }

    public Patient(String id, String name, int age, String phone) {
        super(id, name);
        setAge(age);
        this.contact = new Contact(phone);
    }

    public int getAge() { return age; }
    public String getPhone() { return contact.phone; }
    public void setAge(int age) { this.age = Validator.age(age); }
    public void setPhone(String phone) { contact.phone = Validator.required(phone, "Phone"); }

    @Override public Patient clone() {
        try {
            Patient copy = (Patient) super.clone();
            copy.contact = new Contact(contact.phone);
            return copy;
        } catch (CloneNotSupportedException impossible) { throw new AssertionError(impossible); }
    }

    @Override public String describe() { return "Patient " + getId() + " | " + getName() + " | age " + age; }
}
