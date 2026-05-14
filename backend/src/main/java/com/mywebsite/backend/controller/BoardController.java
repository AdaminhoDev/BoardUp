package com.mywebsite.backend.controller;

import com.mywebsite.backend.dto.BoardRequest;
import com.mywebsite.backend.dto.BoardResponse;
import com.mywebsite.backend.service.BoardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @GetMapping
    public List<BoardResponse> getBoards(@PathVariable Long projectId) {
        return boardService.getBoards(projectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BoardResponse createBoard(
            @PathVariable Long projectId,
            @Valid @RequestBody BoardRequest request) {
        return boardService.createBoard(projectId, request);
    }

    @DeleteMapping("/{boardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBoard(@PathVariable Long projectId, @PathVariable Long boardId) {
        boardService.deleteBoard(projectId, boardId);
    }
}
