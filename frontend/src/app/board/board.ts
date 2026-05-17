import { Component, DestroyRef, inject, OnDestroy, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { CdkDragDrop, DragDropModule, moveItemInArray, transferArrayItem } from '@angular/cdk/drag-drop';
import { CardService } from '../core/services/card.service';
import { ProjectService } from '../core/services/project.service';
import { WebSocketService } from '../core/services/websocket.service';
import { AuthService } from '../core/services/auth.service';
import { BoardEvent, BoardResponse, CardResponse, CardStatus, KanbanColumn } from '../core/models/project.models';

@Component({
  selector: 'app-board',
  imports: [
    RouterLink,
    ReactiveFormsModule,
    MatButtonModule,
    MatIconModule,
    MatToolbarModule,
    MatFormFieldModule,
    MatInputModule,
    MatSnackBarModule,
    DragDropModule,
  ],
  templateUrl: './board.html',
  styleUrl: './board.scss',
})
export class Board implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private cardService = inject(CardService);
  private projectService = inject(ProjectService);
  private wsService = inject(WebSocketService);
  private authService = inject(AuthService);
  private snackBar = inject(MatSnackBar);

  readonly currentUser = this.authService.currentUser;
  private destroyRef = inject(DestroyRef);
  private fb = inject(FormBuilder);

  projectId!: number;
  boardId!: number;
  board: BoardResponse | null = null;
  isLoading = true;

  columns: KanbanColumn[] = [
    { status: 'TODO',        label: 'À faire',  cards: [] },
    { status: 'IN_PROGRESS', label: 'En cours', cards: [] },
    { status: 'DONE',        label: 'Terminé',  cards: [] },
  ];

  columnIds = this.columns.map(c => c.status);

  activeAddColumn: CardStatus | null = null;
  addForm = this.fb.group({ title: ['', Validators.required] });

  ngOnInit() {
    this.projectId = Number(this.route.snapshot.params['projectId']);
    this.boardId   = Number(this.route.snapshot.params['boardId']);

    this.loadBoard();
    this.loadCards();
    this.subscribeToBoard();
  }

  private loadBoard() {
    this.projectService.getBoard(this.boardId).subscribe(b => (this.board = b));
  }

  ngOnDestroy() {
    this.wsService.disconnect();
  }

  private loadCards() {
    this.cardService.getCards(this.boardId).subscribe({
      next: cards => {
        this.columns.forEach(col => {
          col.cards = cards
            .filter(c => c.status === col.status)
            .sort((a, b) => a.position - b.position);
        });
        this.isLoading = false;
      },
      error: () => { this.isLoading = false; },
    });
  }

  private subscribeToBoard() {
    try {
      this.wsService.connect();

      this.wsService.watchBoard(this.boardId).pipe(
        takeUntilDestroyed(this.destroyRef)
      ).subscribe(event => {
        const currentUser = this.authService.currentUser()?.username;
        // Drag-drop already applied an optimistic update; re-applying the WS event would reorder incorrectly
        const isOwnDrag = event.type === 'CARD_MOVED' && event.performedBy === currentUser;

        if (!isOwnDrag) {
          this.applyCardEvent(event);
        }
        this.notify(event);
      });
    } catch (e) {
      console.warn('WebSocket unavailable, running in degraded mode', e);
    }
  }

  // Idempotent — applying the same event twice leaves the column state unchanged
  private applyCardEvent(event: BoardEvent) {
    switch (event.type) {
      case 'CARD_CREATED': {
        const col = this.columns.find(c => c.status === event.card!.status);
        if (col && !col.cards.some(c => c.id === event.card!.id)) {
          col.cards.push(event.card!);
        }
        break;
      }
      case 'CARD_MOVED': {
        for (const col of this.columns) {
          col.cards = col.cards.filter(c => c.id !== event.card!.id);
        }
        const target = this.columns.find(c => c.status === event.card!.status);
        if (target) {
          target.cards.splice(event.card!.position, 0, event.card!);
        }
        break;
      }
      case 'CARD_DELETED': {
        for (const col of this.columns) {
          col.cards = col.cards.filter(c => c.id !== event.cardId);
        }
        break;
      }
    }
  }

  private notify(event: BoardEvent) {
    const currentUser = this.authService.currentUser()?.username;
    const isOwn = event.performedBy === currentUser;
    const actor = isOwn ? 'Vous' : event.performedBy;

    const col = this.columns.find(c => c.status === (event.card?.status ?? null));
    const colLabel = col?.label ?? '';

    const messages: Record<string, string> = isOwn ? {
      CARD_CREATED: `Vous avez ajouté "${event.card?.title}" dans ${colLabel}`,
      CARD_MOVED:   `Vous avez déplacé "${event.card?.title}" vers ${colLabel}`,
      CARD_DELETED: `Vous avez supprimé une carte`,
    } : {
      CARD_CREATED: `${actor} a ajouté "${event.card?.title}" dans ${colLabel}`,
      CARD_MOVED:   `${actor} a déplacé "${event.card?.title}" vers ${colLabel}`,
      CARD_DELETED: `${actor} a supprimé une carte`,
    };

    this.snackBar.open(messages[event.type], 'OK', { duration: 4000 });
  }

  onDrop(event: CdkDragDrop<CardResponse[]>, targetColumn: KanbanColumn) {
    if (event.previousContainer === event.container) {
      moveItemInArray(targetColumn.cards, event.previousIndex, event.currentIndex);
    } else {
      transferArrayItem(
        event.previousContainer.data,
        event.container.data,
        event.previousIndex,
        event.currentIndex
      );
    }

    const movedCard = targetColumn.cards[event.currentIndex];
    this.cardService.moveCard(this.boardId, movedCard.id, {
      status: targetColumn.status,
      position: event.currentIndex,
    }).subscribe();
  }

  showAddForm(status: CardStatus) {
    this.activeAddColumn = status;
    this.addForm.reset();
  }

  onAddCard(column: KanbanColumn) {
    if (this.addForm.invalid) return;
    this.cardService.createCard(this.boardId, {
      title: this.addForm.value.title!,
      status: column.status,
    }).subscribe(() => {
      // WS event is the single source of truth to avoid a race condition
      // where the STOMP message arrives before the HTTP response
      this.activeAddColumn = null;
      this.addForm.reset();
    });
  }

  deleteCard(column: KanbanColumn, card: CardResponse) {
    this.cardService.deleteCard(this.boardId, card.id).subscribe();
  }

  logout() {
    this.authService.logout();
  }

  goBack() {
    this.router.navigate(['/projects', this.projectId]);
  }
}
