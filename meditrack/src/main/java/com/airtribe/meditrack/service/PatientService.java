package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.MedicalEntity;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.Searchable;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;
import java.util.Comparator;
import java.util.List;

public final class PatientService implements Searchable<Patient> {
    private final DataStore<Patient> store = new DataStore<>();

    public Patient add(String name, int age, String phone) {
        Patient patient = new Patient(IdGenerator.eager().next("P"), name, age, phone);
        store.add(patient.getId(), patient);
        return patient.clone();
    }
    public Patient get(String id) { return require(id).clone(); }
    public Patient update(String id, String name, int age, String phone) {
        Patient current = require(id);
        Patient checked = new Patient(current.getId(), name, age, phone);
        current.setName(checked.getName());
        current.setAge(checked.getAge());
        current.setPhone(checked.getPhone());
        return checked;
    }
    public void delete(String id) {
        if (!store.remove(id)) throw new InvalidDataException("Patient not found: " + Validator.id(id));
    }
    public List<Patient> list() {
        return store.all().stream().sorted(Comparator.comparing(MedicalEntity::getId)).map(Patient::clone).toList();
    }
    public Patient searchPatient(String id) { return get(id); }
    public List<Patient> searchPatient(String name, boolean exact) {
        String term = Validator.required(name, "Search term");
        return exact ? list().stream().filter(p -> p.getName().equalsIgnoreCase(term)).toList() : searchByName(term);
    }
    public List<Patient> searchPatient(int age) {
        Validator.age(age);
        return list().stream().filter(p -> p.getAge() == age).toList();
    }
    @Override public List<Patient> searchByName(String name) {
        String term = Validator.required(name, "Search term");
        return list().stream().filter(p -> matchesName(p.getName(), term)).toList();
    }
    private Patient require(String id) {
        return store.find(id).orElseThrow(() -> new InvalidDataException("Patient not found: " + Validator.id(id)));
    }
}
