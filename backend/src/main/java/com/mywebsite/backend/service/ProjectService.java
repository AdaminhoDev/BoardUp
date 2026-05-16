package com.mywebsite.backend.service;

import com.mywebsite.backend.dto.ProjectRequest;
import com.mywebsite.backend.dto.ProjectResponse;
import com.mywebsite.backend.model.Project;
import com.mywebsite.backend.model.User;
import com.mywebsite.backend.repository.ProjectRepository;
import com.mywebsite.backend.repository.ProjectSpecification;
import com.mywebsite.backend.repository.UserRepository;
import org.springframework.data.jpa.domain.Specification;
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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        return toResponse(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects(String search) {
        User user = getCurrentUser();

        List<Project> projects;
        if (search != null && !search.isBlank()) {
            Specification<Project> spec = ProjectSpecification.ownedBy(user)
                    .and(ProjectSpecification.nameOrDescriptionContains(search));
            projects = projectRepository.findAll(spec);
        } else {
            projects = projectRepository.findByOwner(user);
        }

        return projects.stream().map(this::toResponse).toList();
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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        projectRepository.delete(project);
    }
}
