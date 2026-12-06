package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "delivery_proofs")
public class DeliveryProof {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String receiverName;

    @Column(nullable = false, unique = true, length = 20)
    private String confirmationCode;

    @Column(nullable = false)
    private LocalDateTime proofDate = LocalDateTime.now();

    @Column(length = 255)
    private String comment;

    public DeliveryProof() {
    }

    public DeliveryProof(Long id, String receiverName, String confirmationCode, LocalDateTime proofDate,
            String comment) {
        this.id = id;
        this.receiverName = receiverName;
        this.confirmationCode = confirmationCode;
        this.proofDate = proofDate != null ? proofDate : LocalDateTime.now();
        this.comment = comment;
    }

    public Long id() {
        return id;
    }

    public String receiverName() {
        return receiverName;
    }

    public String confirmationCode() {
        return confirmationCode;
    }

    public LocalDateTime proofDate() {
        return proofDate;
    }

    public String comment() {
        return comment;
    }
}