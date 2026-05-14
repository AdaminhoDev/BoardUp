package com.mywebsite.backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// @ManyToOne / @OneToMany : un User possède plusieurs Projects, un Project possède plusieurs Boards
// CascadeType.ALL : supprimer un Project supprime automatiquement ses Boards
// orphanRemoval : un Board retiré de la liste est supprimé en BDD

@Entity
@Table(name = "projects")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = "boards")       // évite la récursion infinie dans toString()
@EqualsAndHashCode(exclude = "boards")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Board> boards = new ArrayList<>();

    @CreationTimestamp
    private LocalDateTime createdAt;
}
