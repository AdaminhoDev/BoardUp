package com.mywebsite.backend.service;

import com.mywebsite.backend.dto.BoardRequest;
import com.mywebsite.backend.dto.BoardResponse;
import com.mywebsite.backend.model.Board;
import com.mywebsite.backend.model.Project;
import com.mywebsite.backend.model.User;
import com.mywebsite.backend.repository.BoardRepository;
import com.mywebsite.backend.repository.ProjectRepository;
import com.mywebsite.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BoardService {

    private final BoardRepository boardRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow();
    }

    private BoardResponse toResponse(Board board) {
        return new BoardResponse(
                board.getId(),
                board.getName(),
                board.getProject().getId(),
                board.getCreatedAt()
        );
    }

    private Project getProjectForCurrentUser(Long projectId) {
        User user = getCurrentUser();
        return projectRepository.findByIdAndOwner(projectId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable"));
    }

    @Transactional(readOnly = true)
    public BoardResponse getBoard(Long boardId) {
        User user = getCurrentUser();
        Board board = boardRepository.findByIdAndProjectOwner(boardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board introuvable"));
        return toResponse(board);
    }

    @Transactional(readOnly = true)
    public List<BoardResponse> getBoards(Long projectId) {
        Project project = getProjectForCurrentUser(projectId);
        return boardRepository.findByProject(project)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BoardResponse createBoard(Long projectId, BoardRequest request) {
        Project project = getProjectForCurrentUser(projectId);
        Board board = Board.builder()
                .name(request.getName())
                .project(project)
                .build();
        return toResponse(boardRepository.save(board));
    }

    @Transactional
    public void deleteBoard(Long projectId, Long boardId) {
        User user = getCurrentUser();
        // vérifie l'accès au projet ET au board en une seule requête
        projectRepository.findByIdAndOwner(projectId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable"));
        Board board = boardRepository.findByIdAndProjectOwner(boardId, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Board introuvable"));
        boardRepository.delete(board);
    }
}
