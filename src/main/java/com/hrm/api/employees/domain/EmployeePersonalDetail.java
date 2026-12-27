package com.hrm.api.employees.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employee_personal_details", indexes = @Index(name = "ix_emp_personal_tenant_employee", columnList = "tenant_id, employee_id"))
public class EmployeePersonalDetail extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false, unique = true)
    private UUID employeeId;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "personal_email", length = 200)
    private String personalEmail = "";

    @Column(name = "contact_number", length = 32)
    private String contactNumber = "";

    @Column(name = "address", length = 500)
    private String address = "";

    @Column(name = "emergency_contact_name", length = 150)
    private String emergencyContactName = "";

    @Column(name = "emergency_contact_phone", length = 32)
    private String emergencyContactPhone = "";

    @Column(name = "emergency_contact_relation", length = 60)
    private String emergencyContactRelation = "";

    @Column(name = "show_birthday_to_peers", nullable = false)
    private boolean showBirthdayToPeers = true;

    @Column(name = "show_anniversary_to_peers", nullable = false)
    private boolean showAnniversaryToPeers = true;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public String getPersonalEmail() { return personalEmail; }
    public void setPersonalEmail(String personalEmail) { this.personalEmail = personalEmail; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) { this.emergencyContactName = emergencyContactName; }
    public String getEmergencyContactPhone() { return emergencyContactPhone; }
    public void setEmergencyContactPhone(String emergencyContactPhone) { this.emergencyContactPhone = emergencyContactPhone; }
    public String getEmergencyContactRelation() { return emergencyContactRelation; }
    public void setEmergencyContactRelation(String emergencyContactRelation) { this.emergencyContactRelation = emergencyContactRelation; }
    public boolean isShowBirthdayToPeers() { return showBirthdayToPeers; }
    public void setShowBirthdayToPeers(boolean showBirthdayToPeers) { this.showBirthdayToPeers = showBirthdayToPeers; }
    public boolean isShowAnniversaryToPeers() { return showAnniversaryToPeers; }
    public void setShowAnniversaryToPeers(boolean showAnniversaryToPeers) { this.showAnniversaryToPeers = showAnniversaryToPeers; }
}
