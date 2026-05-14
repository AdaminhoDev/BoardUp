package com.mywebsite.backend.service;

import com.mywebsite.backend.dto.ProjectRequest;
import com.mywebsite.backend.dto.ProjectResponse;
import com.mywebsite.backend.model.Project;
import com.mywebsite.backend.model.User;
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
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    // SecurityContextHolder contient l'utilisateur authentifié pour la requête courante.
    // Spring Security le peuple automatiquement via notre JwtAuthenticationFilter.
    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email).orElseThrow();
    }

    private ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getOwner().getDisplayName(),
                project.getBoards().size(),
                project.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProject(Long id) {
        User user = getCurrentUser();
        Project project = projectRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable"));
        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        User user = getCurrentUser();
        return projectRepository.findByOwner(user)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest request) {
        User user = getCurrentUser();
        Project project = Project.builder()
                .name(request.getName())
                .description(request.getDescription())
                .owner(user)
                .build();
        return toResponse(projectRepository.save(project));
    }

    @Transactional
    public void deleteProject(Long id) {
        User user = getCurrentUser();
        Project project = projectRepository.findByIdAndOwner(id, user)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable"));
        projectRepository.delete(project);
    }
}
