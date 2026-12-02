package com.mywebsite.backend;

import com.mywebsite.backend.model.Board;
import com.mywebsite.backend.model.Card;
import com.mywebsite.backend.model.CardStatus;
import com.mywebsite.backend.model.Project;
import com.mywebsite.backend.model.User;
import com.mywebsite.backend.repository.BoardRepository;
import com.mywebsite.backend.repository.CardRepository;
import com.mywebsite.backend.repository.ProjectRepository;
import com.mywebsite.backend.repository.UserRepository;
import com.mywebsite.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.stream.IntStream;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CardControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired ProjectRepository projectRepository;
    @Autowired BoardRepository boardRepository;
    @Autowired CardRepository cardRepository;
    @Autowired JwtService jwtService;
    @Autowired PasswordEncoder passwordEncoder;

    private String ownerToken;
    private String otherToken;
    private long boardId;

    @BeforeEach
    void setUp() {
        cardRepository.deleteAllInBatch();
        boardRepository.deleteAllInBatch();
        projectRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();

        User owner = userRepository.save(User.builder()
                .email("owner@test.com")
                .password(passwordEncoder.encode("pass"))
                .displayName("Owner")
                .build());

        User other = userRepository.save(User.builder()
                .email("other@test.com")
                .password(passwordEncoder.encode("pass"))
                .displayName("Other")
                .build());

        Project project = projectRepository.save(Project.builder()
                .name("Test Project")
                .owner(owner)
                .build());

        Board board = boardRepository.save(Board.builder()
                .name("Test Board")
                .project(project)
                .build());

        boardId = board.getId();
        ownerToken = jwtService.generateToken(owner);
        otherToken = jwtService.generateToken(other);
    }

    // --- GET ---

    @Test
    void getCards_ownerReturns200() throws Exception {
        mockMvc.perform(get("/api/boards/" + boardId + "/cards")
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
    }

    @Test
    void getCards_otherUserReturns404() throws Exception {
        mockMvc.perform(get("/api/boards/" + boardId + "/cards")
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getCards_noTokenReturns403() throws Exception {
        mockMvc.perform(get("/api/boards/" + boardId + "/cards"))
                .andExpect(status().isForbidden());
    }

    // --- POST ---

    @Test
    void createCard_ownerReturns201() throws Exception {
        mockMvc.perform(post("/api/boards/" + boardId + "/cards")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title": "New card"}
                        """))
                .andExpect(status().isCreated());
    }

    @Test
    void createCard_otherUserReturns404() throws Exception {
        mockMvc.perform(post("/api/boards/" + boardId + "/cards")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title": "New card"}
                        """))
                .andExpect(status().isNotFound());
    }

    @Test
    void createCard_noTokenReturns403() throws Exception {
        mockMvc.perform(post("/api/boards/" + boardId + "/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title": "New card"}
                        """))
                .andExpect(status().isForbidden());
    }

    // --- PATCH ---

    @Test
    void moveCard_ownerReturns200() throws Exception {
        Card card = savedCard();
        mockMvc.perform(patch("/api/boards/" + boardId + "/cards/" + card.getId() + "/move")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status": "DONE", "position": 0}
                        """))
                .andExpect(status().isOk());
    }

    @Test
    void moveCard_otherUserReturns404() throws Exception {
        Card card = savedCard();
        mockMvc.perform(patch("/api/boards/" + boardId + "/cards/" + card.getId() + "/move")
                .header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status": "DONE", "position": 0}
                        """))
                .andExpect(status().isNotFound());
    }

    @Test
    void moveCard_noTokenReturns403() throws Exception {
        mockMvc.perform(patch("/api/boards/" + boardId + "/cards/1/move")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status": "DONE", "position": 0}
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void moveCard_betweenColumnsReordersBothColumns() throws Exception {
        Card a = savedCard("A", CardStatus.TODO, 0);
        savedCard("B", CardStatus.TODO, 1);
        savedCard("C", CardStatus.TODO, 2);
        savedCard("X", CardStatus.DONE, 0);
        savedCard("Y", CardStatus.DONE, 1);

        move(a, "DONE", 1);

        expectColumn("TODO", "B", "C");
        expectColumn("DONE", "X", "A", "Y");
    }

    @Test
    void moveCard_downInSameColumnReordersColumn() throws Exception {
        Card a = savedCard("A", CardStatus.TODO, 0);
        savedCard("B", CardStatus.TODO, 1);
        savedCard("C", CardStatus.TODO, 2);

        move(a, "TODO", 1);

        expectColumn("TODO", "B", "A", "C");
    }

    @Test
    void moveCard_upInSameColumnReordersColumn() throws Exception {
        savedCard("A", CardStatus.TODO, 0);
        savedCard("B", CardStatus.TODO, 1);
        Card c = savedCard("C", CardStatus.TODO, 2);

        move(c, "TODO", 0);

        expectColumn("TODO", "C", "A", "B");
    }

    @Test
    void moveCard_positionPastTheEndGoesLast() throws Exception {
        Card a = savedCard("A", CardStatus.TODO, 0);
        savedCard("X", CardStatus.DONE, 0);

        move(a, "DONE", 99);

        expectColumn("DONE", "X", "A");
    }

    // --- DELETE ---

    @Test
    void deleteCard_ownerReturns204() throws Exception {
        Card card = savedCard();
        mockMvc.perform(delete("/api/boards/" + boardId + "/cards/" + card.getId())
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteCard_otherUserReturns404() throws Exception {
        Card card = savedCard();
        mockMvc.perform(delete("/api/boards/" + boardId + "/cards/" + card.getId())
                .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteCard_noTokenReturns403() throws Exception {
        mockMvc.perform(delete("/api/boards/" + boardId + "/cards/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteCard_renumbersColumnSoNewCardGoesLast() throws Exception {
        Card a = savedCard("A", CardStatus.TODO, 0);
        savedCard("B", CardStatus.TODO, 1);
        savedCard("C", CardStatus.TODO, 2);

        mockMvc.perform(delete("/api/boards/" + boardId + "/cards/" + a.getId())
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/boards/" + boardId + "/cards")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title": "D"}
                        """))
                .andExpect(status().isCreated());

        expectColumn("TODO", "B", "C", "D");
    }

    private void move(Card card, String status, int position) throws Exception {
        mockMvc.perform(patch("/api/boards/" + boardId + "/cards/" + card.getId() + "/move")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status": "%s", "position": %d}
                        """.formatted(status, position)))
                .andExpect(status().isOk());
    }

    private void expectColumn(String status, String... titles) throws Exception {
        Integer[] positions = IntStream.range(0, titles.length).boxed().toArray(Integer[]::new);
        String column = "$[?(@.status == '" + status + "')]";

        mockMvc.perform(get("/api/boards/" + boardId + "/cards")
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(jsonPath(column + ".title", contains(titles)))
                .andExpect(jsonPath(column + ".position", contains(positions)));
    }

    private Card savedCard() {
        return savedCard("Test card", CardStatus.TODO, 0);
    }

    private Card savedCard(String title, CardStatus status, int position) {
        Board board = boardRepository.findById(boardId).orElseThrow();
        return cardRepository.save(Card.builder()
                .title(title)
                .status(status)
                .position(position)
                .board(board)
                .build());
    }
}
