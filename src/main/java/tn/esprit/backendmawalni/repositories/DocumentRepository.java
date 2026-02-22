package tn.esprit.backendmawalni.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.backendmawalni.entities.Document;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    // 1️⃣ Récupérer tous les documents d’un projet spécifique
    List<Document> findByProject_ProjectId(Long projectId);

    // 2️⃣ Récupérer un document par son ID (déjà fourni par JpaRepository)
    // Optional<Document> findById(Long documentId); ← JpaRepository le fournit déjà

    // 3️⃣ Récupérer tous les documents (déjà fourni par JpaRepository)
    // List<Document> findAll(); ← JpaRepository le fournit déjà
}