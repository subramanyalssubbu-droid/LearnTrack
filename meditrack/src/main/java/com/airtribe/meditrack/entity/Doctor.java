package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.util.Validator;
import java.math.BigDecimal;

public final class Doctor extends Person {
    private Specialization specialization;
    private BigDecimal consultationFee;

    public Doctor(String id, String name, Specialization specialization, BigDecimal consultationFee) {
        super(id, name);
        setSpecialization(specialization);
        setConsultationFee(consultationFee);
    }

    public Doctor(Doctor source) {
        this(source.getId(), source.getName(), source.getSpecialization(), source.getConsultationFee());
    }
    public Specialization getSpecialization() { return specialization; }
    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setSpecialization(Specialization value) { specialization = Validator.present(value, "Specialization"); }
    public void setConsultationFee(BigDecimal value) { consultationFee = Validator.fee(value); }
    @Override public String describe() {
        return "Doctor " + getId() + " | " + getName() + " | " + specialization + " | INR " + consultationFee;
    }
}
