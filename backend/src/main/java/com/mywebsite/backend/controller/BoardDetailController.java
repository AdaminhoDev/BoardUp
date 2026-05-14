package com.mywebsite.backend.controller;

import com.mywebsite.backend.dto.BoardResponse;
import com.mywebsite.backend.service.BoardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardDetailController {

    private final BoardService boardService;

    @GetMapping("/{boardId}")
    public BoardResponse getBoard(@PathVariable Long boardId) {
        return boardService.getBoard(boardId);
    }
}
