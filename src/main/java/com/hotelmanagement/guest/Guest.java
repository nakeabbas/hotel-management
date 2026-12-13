package com.hotelmanagement.guest;

import com.hotelmanagement.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

/** A person who can hold reservations. Soft-deleted to keep history intact. */
@Getter
@Entity
@Table(name = "guest", uniqueConstraints = @UniqueConstraint(name = "uk_guest_email", columnNames = "email"))
@SQLDelete(sql = "UPDATE guest SET deleted = true, version = version + 1 WHERE version = ? AND id = ?")
@SQLRestriction("deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Guest extends BaseEntity {

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, length = 320)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(length = 80)
    private String nationality;

    @Column(name = "id_document", length = 60)
    private String idDocument;

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false)
    private boolean deleted = false;

    public Guest(String firstName, String lastName, String email, String phone, String nationality, String idDocument) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.nationality = nationality;
        this.idDocument = idDocument;
    }

    public void updateContact(String firstName, String lastName, String phone, String nationality, String idDocument) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.nationality = nationality;
        this.idDocument = idDocument;
    }

    public String fullName() {
        return firstName + " " + lastName;
    }
}
