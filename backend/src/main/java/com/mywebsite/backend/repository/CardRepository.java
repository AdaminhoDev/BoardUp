package com.mywebsite.backend.repository;

import com.mywebsite.backend.model.Board;
import com.mywebsite.backend.model.Card;
import com.mywebsite.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CardRepository extends JpaRepository<Card, Long> {
    List<Card> findByBoardOrderByPosition(Board board);
    Optional<Card> findByIdAndBoardProjectOwner(Long id, User owner);
}
