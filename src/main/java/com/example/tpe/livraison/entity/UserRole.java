package com.example.tpe.livraison.entity;

public enum UserRole {
    ADMIN("Administrateur"),
    MANAGER("Manager"),
    OPERATOR("Opérateur"),
    USER("Utilisateur"),
    CLIENT("Client"),
    ENTREPRISE("Entreprise"),
    LIVREUR("Livreur");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}