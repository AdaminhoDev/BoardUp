export interface ProjectRequest {
  name: string;
  description?: string;
}

export interface ProjectResponse {
  id: number;
  name: string;
  description: string;
  ownerUsername: string;
  boardCount: number;
  createdAt: string;
}

export interface BoardRequest {
  name: string;
}

export interface BoardResponse {
  id: number;
  name: string;
  projectId: number;
  createdAt: string;
}

export type CardStatus = 'TODO' | 'IN_PROGRESS' | 'DONE';

export interface CardRequest {
  title: string;
  description?: string;
  status?: CardStatus;
}

export interface CardResponse {
  id: number;
  title: string;
  description: string;
  status: CardStatus;
  position: number;
  boardId: number;
  createdAt: string;
}

export interface CardMoveRequest {
  status: CardStatus;
  position: number;
}

// Colonne du kanban — construite côté frontend à partir des cards
export interface KanbanColumn {
  status: CardStatus;
  label: string;
  cards: CardResponse[];
}
