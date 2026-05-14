import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { CardMoveRequest, CardRequest, CardResponse } from '../models/project.models';

@Injectable({ providedIn: 'root' })
export class CardService {

  private readonly API_URL = 'http://localhost:8080/api/boards';

  constructor(private http: HttpClient) {}

  getCards(boardId: number) {
    return this.http.get<CardResponse[]>(`${this.API_URL}/${boardId}/cards`);
  }

  createCard(boardId: number, data: CardRequest) {
    return this.http.post<CardResponse>(`${this.API_URL}/${boardId}/cards`, data);
  }

  // PATCH /boards/:boardId/cards/:cardId/move
  // Contrairement à PUT (remplacement complet), PATCH ne met à jour que les champs envoyés
  moveCard(boardId: number, cardId: number, data: CardMoveRequest) {
    return this.http.patch<CardResponse>(
      `${this.API_URL}/${boardId}/cards/${cardId}/move`,
      data
    );
  }

  deleteCard(boardId: number, cardId: number) {
    return this.http.delete(`${this.API_URL}/${boardId}/cards/${cardId}`);
  }
}
