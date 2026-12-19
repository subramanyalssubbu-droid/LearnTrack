package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.MedicalEntity;
import com.airtribe.meditrack.entity.Specialization;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.Searchable;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

public final class DoctorService implements Searchable<Doctor> {
    private final DataStore<Doctor> store = new DataStore<>();

    public Doctor add(String name, Specialization specialization, BigDecimal fee) {
        Doctor doctor = new Doctor(IdGenerator.eager().next("D"), name, specialization, fee);
        store.add(doctor.getId(), doctor);
        return new Doctor(doctor);
    }
    public Doctor get(String id) { return new Doctor(require(id)); }
    public Doctor update(String id, String name, Specialization specialization, BigDecimal fee) {
        Doctor current = require(id);
        Doctor checked = new Doctor(current.getId(), name, specialization, fee);
        current.setName(checked.getName());
        current.setSpecialization(checked.getSpecialization());
        current.setConsultationFee(checked.getConsultationFee());
        return checked;
    }
    public void delete(String id) {
        if (!store.remove(id)) throw new InvalidDataException("Doctor not found: " + Validator.id(id));
    }
    public List<Doctor> list() {
        return store.all().stream().sorted(Comparator.comparing(MedicalEntity::getId)).map(Doctor::new).toList();
    }
    @Override public List<Doctor> searchByName(String name) {
        String term = Validator.required(name, "Search term");
        return list().stream().filter(d -> matchesName(d.getName(), term)).toList();
    }
    public List<Doctor> bySpecialization(Specialization specialization) {
        Validator.present(specialization, "Specialization");
        return list().stream().filter(d -> d.getSpecialization() == specialization).toList();
    }
    public BigDecimal averageFee() {
        List<Doctor> doctors = list();
        if (doctors.isEmpty()) return BigDecimal.ZERO.setScale(2);
        return doctors.stream().map(Doctor::getConsultationFee).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(doctors.size()), 2, RoundingMode.HALF_UP);
    }
    private Doctor require(String id) {
        return store.find(id).orElseThrow(() -> new InvalidDataException("Doctor not found: " + Validator.id(id)));
    }
}
