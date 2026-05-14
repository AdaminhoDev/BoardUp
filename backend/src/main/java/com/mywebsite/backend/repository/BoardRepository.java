package com.mywebsite.backend.repository;

import com.mywebsite.backend.model.Board;
import com.mywebsite.backend.model.Project;
import com.mywebsite.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BoardRepository extends JpaRepository<Board, Long> {
    List<Board> findByProject(Project project);
    // Spring Data dérive cette méthode en : WHERE board.id = ? AND board.project.owner = ?
    Optional<Board> findByIdAndProjectOwner(Long id, User owner);
}
